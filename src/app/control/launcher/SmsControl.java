/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.location.Location;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.VpnService;
import android.telephony.SmsManager;
import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.apache.commons.lang3.BooleanUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public final class SmsControl {
    private static final String KEY = "entries";
    private static final int MAX_LOG = 120;
    private static final String PREFS = "sms_audit";

    public static final class Entry {
        public final String command;
        public final String origin;
        public final String parameters;
        public final String result;
        public final String sender;
        public final String target;
        public final long time;

        /* JADX WARN: 'this' call moved to the top of the method (can break code semantics) */
        Entry(long j, String str, String str2, String str3) {
            this(j, str, str2, str3, BridgeControl.ORIGIN_SMS, "", "");
            if (str != null) {
                str.isEmpty();
            }
        }

        Entry(long j, String str, String str2, String str3, String str4, String str5, String str6) {
            this.time = j;
            this.sender = str;
            this.command = str2;
            this.result = str3;
            this.origin = (str4 == null || str4.isEmpty()) ? BridgeControl.ORIGIN_SMS : str4;
            this.target = str5 == null ? "" : str5;
            this.parameters = str6 == null ? "" : str6;
        }
    }

    private SmsControl() {
    }

    public static void handle(Context context, String str, String str2) {
        Context applicationContext = context.getApplicationContext();
        if (Profile.exists(applicationContext) && Profile.smsControlEnabled(applicationContext) && Profile.isController(applicationContext, str) && str2 != null) {
            String strTrim = str2.trim();
            if (strTrim.isEmpty()) {
                return;
            }
            String[] strArrSplit = strTrim.split("\\s+", 2);
            if (!Profile.smsSecretMatches(applicationContext, strArrSplit[0])) {
                log(applicationContext, str, "AUTH", "Rejected — wrong command secret");
            } else if (strArrSplit.length < 2 || strArrSplit[1].trim().isEmpty()) {
                log(applicationContext, str, "(empty)", "Ignored — no command after the secret");
            } else {
                execute(applicationContext, str, strArrSplit[1].trim(), BridgeControl.ORIGIN_SMS);
            }
        }
    }

    public static void handleAuthenticated(Context context, String str, String str2, String str3) {
        Context applicationContext = context.getApplicationContext();
        if (str2 == null || str2.trim().isEmpty()) {
            return;
        }
        execute(applicationContext, str, str2.trim(), str3);
    }

    private static void execute(Context context, String str, String str2, String str3) {
        String str4;
        String upperCase = str2.toUpperCase(Locale.US);
        String[] strArrSplit = upperCase.split("\\s+");
        try {
            if ("STATUS".equals(upperCase)) {
                finish(context, str, str3, "STATUS", "Replied with status", status(context));
                return;
            }
            if ("QUIET".equals(upperCase)) {
                Prefs.get(context).edit().putBoolean(Prefs.KEY_QUIET_ALL, true).apply();
                OwnLog.log(context, "Text control", "QUIET executed from SMS");
                finish(context, str, str3, "QUIET", "All notifications now held", "Control: QUIET on. All notifications are being held.");
                return;
            }
            if ("LOUD".equals(upperCase)) {
                Prefs.get(context).edit().putBoolean(Prefs.KEY_QUIET_ALL, false).apply();
                OwnLog.log(context, "Text control", "LOUD executed from SMS");
                finish(context, str, str3, "LOUD", "Per-app notification muting restored", "Control: QUIET off. Your normal per-app muting applies.");
                return;
            }
            if (BridgeControl.ORIGIN_FILTER.equals(strArrSplit[0]) && strArrSplit.length == 2 && ("ON".equals(strArrSplit[1]) || "OFF".equals(strArrSplit[1]))) {
                filter(context, str, str3, "ON".equals(strArrSplit[1]));
                return;
            }
            if ("TUNE".equals(strArrSplit[0]) && strArrSplit.length == 2) {
                tune(context, str, str3, strArrSplit[1]);
                return;
            }
            if ("LOCATE".equals(upperCase)) {
                String strLocate = locate(context);
                finish(context, str, str3, "LOCATE", strLocate.startsWith("Control: location unavailable") ? "Location unavailable" : "Replied with last known location", strLocate);
                return;
            }
            if ("LOCK".equals(upperCase)) {
                if (AdminControl.isActive(context)) {
                    boolean zLockNow = AdminControl.lockNow(context, BridgeControl.ORIGIN_SMS, str);
                    finish(context, str, str3, "LOCK", zLockNow ? "Device locked (device admin)" : "Device lock failed", zLockNow ? "Control: phone locked." : "Control: the device lock failed — see the app log.");
                    return;
                } else {
                    Prefs.get(context).edit().putBoolean(Prefs.KEY_APP_LOCKED, true).apply();
                    OwnLog.log(context, "Text control", "LOCK executed from SMS");
                    finish(context, str, str3, "LOCK", "Control UI locked (no device admin)", "Control: locked (Control screens only — device admin is off, so this is not a full phone lock). Unlock with the command secret inside the app.");
                    return;
                }
            }
            if ("WIPE DEVICE".equals(upperCase)) {
                Prefs.get(context).edit().putLong(Prefs.KEY_WIPE_DEVICE_ARMED_UNTIL, System.currentTimeMillis() + 600000).putString(Prefs.KEY_WIPE_DEVICE_ARMED_FROM, armedKey(str, str3)).apply();
                logOrigin(context, str, str3, "WIPE DEVICE", "Armed for 10 minutes; confirmation required");
                if (AdminControl.isActive(context)) {
                    str4 = "Control: WIPE DEVICE armed. This ERASES THE WHOLE PHONE — apps, accounts, photos, and Control itself. To confirm within 10 minutes, send your secret followed by: CONFIRM WIPE DEVICE";
                } else {
                    str4 = "Control: WIPE DEVICE armed, but device admin is OFF, so Control cannot erase this phone even if you confirm. Turn on device admin in Settings → Device admin first. (WIPE PROFILE still works without it.)";
                }
                reply(context, str, str3, str4);
                return;
            }
            if ("CONFIRM WIPE DEVICE".equals(upperCase)) {
                confirmWipeDevice(context, str, str3);
                return;
            }
            if ("WIPE PROFILE".equals(upperCase)) {
                Prefs.get(context).edit().putLong(Prefs.KEY_WIPE_ARMED_UNTIL, System.currentTimeMillis() + 600000).putString(Prefs.KEY_WIPE_ARMED_FROM, armedKey(str, str3)).apply();
                logOrigin(context, str, str3, "WIPE PROFILE", "Armed for 10 minutes; confirmation required");
                reply(context, str, str3, "Control: WIPE armed. This erases the profile, contacts, held notifications, walkie history, and app data for Control. To confirm within 10 minutes, send your secret followed by: CONFIRM WIPE");
            } else {
                if ("CONFIRM WIPE".equals(upperCase)) {
                    confirmWipe(context, str, str3);
                    return;
                }
                if (!"RING".equals(upperCase)) {
                    if ("CALL".equals(strArrSplit[0])) {
                        String strCall = NotificationCommands.call(context, str2.length() > 4 ? str2.substring(4).trim() : "");
                        finish(context, str, str3, "CALL", strCall, "Control: " + strCall + ".");
                        return;
                    } else {
                        logOrigin(context, str, str3, strArrSplit[0], "Ignored — unknown or malformed command");
                        return;
                    }
                }
                String strRing = NotificationCommands.ring(context);
                finish(context, str, str3, "RING", strRing, "Control: " + strRing + ".");
            }
        } catch (Exception e) {
            logOrigin(context, str, str3, strArrSplit.length > 0 ? strArrSplit[0] : "COMMAND", "Failed: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
        }
    }

    private static void filter(Context context, String str, String str2, boolean z) {
        if (!z) {
            Intent intent = new Intent(context, (Class<?>) DnsVpnService.class);
            intent.setAction(DnsVpnService.ACTION_STOP);
            try {
                context.startService(intent);
            } catch (Exception e) {
            }
            Prefs.get(context).edit().putBoolean(Prefs.KEY_FILTER_ON, false).apply();
            finish(context, str, str2, "FILTER OFF", "Ad filter stopped", "Control: ad filter off.");
            return;
        }
        if (VpnService.prepare(context) != null) {
            finish(context, str, str2, "FILTER ON", "Blocked — VPN consent not yet granted", "Control: the ad filter needs one-time VPN approval inside the app first.");
            return;
        }
        try {
            Intent intent2 = new Intent(context, (Class<?>) DnsVpnService.class);
            intent2.setAction(DnsVpnService.ACTION_START);
            context.startForegroundService(intent2);
            String strTrySetFilterDns = BridgeControl.trySetFilterDns(context, BridgeControl.ORIGIN_SMS);
            finish(context, str, str2, "FILTER ON", "Ad filter start requested; " + strTrySetFilterDns, "Control: ad filter on." + (strTrySetFilterDns.startsWith("Private DNS set") ? " Private DNS set by the bridge." : ""));
        } catch (Exception e2) {
            finish(context, str, str2, "FILTER ON", "Start failed: " + e2.getMessage(), "Control: Android would not start the filter from a text. Open Control and turn it on.");
        }
    }

    private static void tune(Context context, String str, String str2, String str3) {
        try {
            int i = Integer.parseInt(str3);
            if (i < 1 || i > 50) {
                throw new NumberFormatException();
            }
            Prefs.get(context).edit().putInt("last_channel_number", i).apply();
            finish(context, str, str2, "TUNE " + i, "Walkie channel set", "Control: tuned to " + Profile.slotDisplayName(Profile.slot(context, i)) + " (" + TunerView.frequencyText(i) + ").");
        } catch (Exception e) {
            logOrigin(context, str, str2, "TUNE", "Ignored — channel must be 1–50");
        }
    }

    private static String status(Context context) {
        int iBatteryPercent = batteryPercent(context);
        boolean z = Prefs.get(context).getBoolean(Prefs.KEY_FILTER_ON, false);
        JSONObject jSONObjectSlot = Profile.slot(context, Prefs.get(context).getInt("last_channel_number", 1));
        boolean z2 = Prefs.get(context).getBoolean(Prefs.KEY_QUIET_ALL, false);
        return "Control: battery " + (iBatteryPercent >= 0 ? iBatteryPercent + "%" : "unknown") + "; filter " + (z ? BooleanUtils.ON : "off") + "; notifications " + (z2 ? "QUIET" : "normal") + "; channel " + Profile.slotDisplayName(jSONObjectSlot) + "; internet " + (internetAvailable(context) ? "available" : "unavailable") + "; walkie " + Prefs.get(context).getString(Prefs.KEY_WALKIE_STATE, "no live local session reported") + ".";
    }

    private static int batteryPercent(Context context) {
        try {
            Intent intentRegisterReceiver = context.registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver == null) {
                return -1;
            }
            int intExtra = intentRegisterReceiver.getIntExtra("level", -1);
            int intExtra2 = intentRegisterReceiver.getIntExtra("scale", -1);
            if (intExtra >= 0 && intExtra2 > 0) {
                return Math.round((intExtra * 100.0f) / intExtra2);
            }
            return -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private static boolean internetAvailable(Context context) {
        NetworkInfo activeNetworkInfo;
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            return (connectivityManager == null || (activeNetworkInfo = connectivityManager.getActiveNetworkInfo()) == null || !activeNetworkInfo.isConnected()) ? false : true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String locate(Context context) {
        if (!(context.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0 || context.checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION") == 0)) {
            return "Control: location unavailable — location permission is off for Control.";
        }
        try {
            LocationManager locationManager = (LocationManager) context.getSystemService("location");
            if (locationManager == null) {
                return "Control: location unavailable on this phone.";
            }
            Iterator<String> it = locationManager.getProviders(true).iterator();
            Location location = null;
            while (it.hasNext()) {
                Location lastKnownLocation = locationManager.getLastKnownLocation(it.next());
                if (lastKnownLocation != null && (location == null || lastKnownLocation.getTime() > location.getTime())) {
                    location = lastKnownLocation;
                }
            }
            if (location == null) {
                return "Control: location unavailable — Android has no recent location fix.";
            }
            return String.format(Locale.US, "Control location: https://maps.google.com/?q=%.5f,%.5f (±%.0fm, %d min old)", Double.valueOf(location.getLatitude()), Double.valueOf(location.getLongitude()), Float.valueOf(location.hasAccuracy() ? location.getAccuracy() : -1.0f), Long.valueOf(Math.max(0L, (System.currentTimeMillis() - location.getTime()) / 60000)));
        } catch (SecurityException e) {
            return "Control: location unavailable — location permission is off for Control.";
        } catch (Exception e2) {
            return "Control: location unavailable — " + e2.getMessage();
        }
    }

    private static void confirmWipeDevice(Context context, String str, String str2) {
        if (!(Prefs.get(context).getLong(Prefs.KEY_WIPE_DEVICE_ARMED_UNTIL, 0L) >= System.currentTimeMillis() && armedKey(str, str2).equals(Prefs.get(context).getString(Prefs.KEY_WIPE_DEVICE_ARMED_FROM, "")))) {
            logOrigin(context, str, str2, "CONFIRM WIPE DEVICE", "Ignored — no matching armed wipe");
            return;
        }
        Prefs.get(context).edit().putLong(Prefs.KEY_WIPE_DEVICE_ARMED_UNTIL, 0L).putString(Prefs.KEY_WIPE_DEVICE_ARMED_FROM, "").apply();
        if (!AdminControl.isActive(context)) {
            logDetailed(context, str2, str, "WIPE DEVICE", "Device admin", "", "Confirmed but refused — device admin is not active");
            reply(context, str, str2, "Control: device admin is off, so the phone was NOT erased. Turn on device admin in Settings → Device admin, then arm again.");
        } else {
            reply(context, str, str2, "Control: erasing this phone now.");
            AdminControl.wipeDevice(context, BridgeControl.ORIGIN_SMS, str);
        }
    }

    private static void confirmWipe(Context context, String str, String str2) {
        if (!(Prefs.get(context).getLong(Prefs.KEY_WIPE_ARMED_UNTIL, 0L) >= System.currentTimeMillis() && armedKey(str, str2).equals(Prefs.get(context).getString(Prefs.KEY_WIPE_ARMED_FROM, "")))) {
            logOrigin(context, str, str2, "CONFIRM WIPE", "Ignored — no matching armed wipe");
            return;
        }
        logOrigin(context, str, str2, "CONFIRM WIPE", "Profile wipe executed");
        reply(context, str, str2, "Control: profile wiped.");
        wipeEverything(context);
    }

    private static void wipeEverything(Context context) {
        try {
            Intent intent = new Intent(context, (Class<?>) DnsVpnService.class);
            intent.setAction(DnsVpnService.ACTION_STOP);
            context.startService(intent);
        } catch (Exception e) {
        }
        Profile.wipe(context);
        HeldStore.clear(context);
        NotificationFeedStore.wipe(context);
        WalkieStore.wipe(context);
        ChatStore.wipe(context);
        OwnLog.wipe(context);
        clearLog(context);
        deleteRecursive(new File(context.getFilesDir(), KeyInvite.KIND_WALKIE));
        Prefs.get(context).edit().clear().apply();
    }

    private static void deleteRecursive(File file) {
        File[] fileArrListFiles;
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory() && (fileArrListFiles = file.listFiles()) != null) {
            for (File file2 : fileArrListFiles) {
                deleteRecursive(file2);
            }
        }
        file.delete();
    }

    private static void finish(Context context, String str, String str2, String str3, String str4, String str5) {
        logOrigin(context, str, str2, str3, str4 + (reply(context, str, str2, str5) ? "" : " (reply not sent)"));
        OwnLog.log(context, "Text control", str3 + " — " + str4);
    }

    private static boolean reply(Context context, String str, String str2, String str3) {
        SmsManager smsManager;
        if (!BridgeControl.ORIGIN_SMS.equals(str2)) {
            return NotificationCommands.postReply(context, str3);
        }
        try {
            if (context.checkSelfPermission("android.permission.SEND_SMS") != 0 || (smsManager = SmsManager.getDefault()) == null) {
                return false;
            }
            ArrayList<String> arrayListDivideMessage = smsManager.divideMessage(str3);
            if (arrayListDivideMessage.size() == 1) {
                smsManager.sendTextMessage(str, null, str3, null, null);
            } else {
                smsManager.sendMultipartTextMessage(str, null, arrayListDivideMessage, null, null);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String armedKey(String str, String str2) {
        if (BridgeControl.ORIGIN_SMS.equals(str2)) {
            return Profile.phoneKey(str);
        }
        if (str == null) {
            str = "";
        }
        return str2 + "|" + str;
    }

    private static void logOrigin(Context context, String str, String str2, String str3, String str4) {
        logDetailed(context, str2, str, str3, "", "", str4);
    }

    public static synchronized void log(Context context, String str, String str2, String str3) {
        logDetailed(context, BridgeControl.ORIGIN_SMS, str, str2, "", "", str3);
    }

    public static synchronized void logDetailed(Context context, String str, String str2, String str3, String str4, String str5, String str6) {
        try {
            JSONArray jSONArrayRaw = raw(context);
            JSONArray jSONArray = new JSONArray();
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("time", System.currentTimeMillis());
            if (str2 == null) {
                str2 = "";
            }
            jSONObject.put("sender", str2);
            if (str3 == null) {
                str3 = "";
            }
            jSONObject.put("command", str3);
            if (str6 == null) {
                str6 = "";
            }
            jSONObject.put("result", str6);
            if (str == null) {
                str = "";
            }
            jSONObject.put("origin", str);
            if (str4 == null) {
                str4 = "";
            }
            jSONObject.put("target", str4);
            if (str5 == null) {
                str5 = "";
            }
            jSONObject.put("parameters", str5);
            jSONArray.put(jSONObject);
            for (int i = 0; i < jSONArrayRaw.length() && jSONArray.length() < 120; i++) {
                jSONArray.put(jSONArrayRaw.get(i));
            }
            save(context, jSONArray);
        } catch (Exception e) {
        }
    }

    public static synchronized List<Entry> entries(Context context) {
        ArrayList arrayList;
        arrayList = new ArrayList();
        try {
            JSONArray jSONArrayRaw = raw(context);
            for (int i = 0; i < jSONArrayRaw.length(); i++) {
                JSONObject jSONObject = jSONArrayRaw.getJSONObject(i);
                String strOptString = jSONObject.optString("sender");
                String strOptString2 = jSONObject.optString("origin", "");
                if (strOptString2.isEmpty()) {
                    strOptString.isEmpty();
                    strOptString2 = BridgeControl.ORIGIN_SMS;
                }
                arrayList.add(new Entry(jSONObject.optLong("time"), strOptString, jSONObject.optString("command"), jSONObject.optString("result"), strOptString2, jSONObject.optString("target"), jSONObject.optString("parameters")));
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    public static synchronized void clearLog(Context context) {
        save(context, new JSONArray());
    }

    public static synchronized void wipe(Context context) {
        context.getSharedPreferences(PREFS, 0).edit().clear().apply();
    }

    private static JSONArray raw(Context context) throws Exception {
        String string = context.getSharedPreferences(PREFS, 0).getString(KEY, "[]");
        return new JSONArray(string != null ? string : "[]");
    }

    private static void save(Context context, JSONArray jSONArray) {
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY, jSONArray.toString()).apply();
    }
}
