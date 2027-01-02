/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public final class MmscIms {
    public static final String CARRIER_LIMIT = "Carrier SMS/MMS from real phones cannot reach 5-digit Control numbers: that needs carrier short-code provisioning and interconnect agreements no app can obtain. This MMSC/IMS service works between Control numbers on the relay; a provider texting number remains the bridge to real carrier messaging.";
    private static final String CHANNEL = "mmsc_ims";
    private static final String PREFS = "mmsc_ims";

    public interface Cb {
        void done(String str);
    }

    public static final class Stored {
        public boolean mine;
        public long time;
        public String kind = "";
        public String from = "";
        public String body = "";
        // 3.386 gateway entries: envelope
        // id + delivery status/error, shown
        // in thread. Empty for older kinds.
        public String id = "";
        public String status = "";
        public String error = "";
        // 3.386 hidden conversation/thread
        // key from the sealed envelope.
        public String conversation = "";
        // 3.387 gateway forward: route the
        // gateway used + thread note (e.g.
        // ambiguous sender), shown in
        // thread status. Empty otherwise.
        public String route = "";
        public String note = "";
    }

    private MmscIms() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("mmsc_ims", 0);
    }

    public static String lastStatus(Context context) {
        return prefs(context).getString("last_status", "");
    }

    public static String inboxSummary(Context context) {
        return prefs(context).getString("inbox_summary", "");
    }

    public static void refresh(Context context, final Cb cb) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.MmscIms$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                MmscIms.lambda$refresh$0(applicationContext, cb);
            }
        }, "mmsc-ims-refresh").start();
    }

    static /* synthetic */ void lambda$refresh$0(Context context, Cb cb) {
        String string;
        try {
            RelayCore relayCoreCore = RelayClient.core(context);
            relayCoreCore.register();
            Map<String, Object> mapMmscStatus = relayCoreCore.mmscStatus();
            Map<String, Object> mapImsRegister = relayCoreCore.imsRegister("control-phone");
            StringBuilder sb = new StringBuilder();
            sb.append("MMSC: ").append(RelayJson.str(mapMmscStatus, "mmsc")).append("\nIMS: ").append(RelayJson.str(mapMmscStatus, "ims")).append("\nYour SIP URI: ");
            List<Object> listArr = RelayJson.arr(mapImsRegister.get("uris"));
            for (int i = 0; i < listArr.size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(String.valueOf(listArr.get(i)));
            }
            sb.append("\nPresence: online (registered)").append("\nRetention: 30 days, max 100 kept, ~1 MB MMS media cap.");
            string = sb.toString();
        } catch (Throwable th) {
            string = "MMSC/IMS unreachable: " + th.getMessage();
        }
        prefs(context).edit().putString("last_status", string).apply();
        if (cb != null) {
            cb.done(string);
        }
    }

    public static void testSendOwn(Context context, final Cb cb) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.MmscIms$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                MmscIms.lambda$testSendOwn$1(applicationContext, cb);
            }
        }, "mmsc-ims-test").start();
    }

    static /* synthetic */ void lambda$testSendOwn$1(Context context, Cb cb) {
        String str;
        try {
            String strMyNumber = CallManager.myNumber(context);
            if (strMyNumber.isEmpty()) {
                str = "Claim your 5-digit Control number first (Connections \u2192 Calls).";
            } else {
                RelayCore relayCoreCore = RelayClient.core(context);
                relayCoreCore.register();
                relayCoreCore.imsRegister("control-phone");
                Map<String, Object> mapMmsSubmit = relayCoreCore.mmsSubmit(strMyNumber, "Control MMSC test", "Test MMS to " + strMyNumber + " via the relay MMSC.");
                Map<String, Object> mapImsSend = relayCoreCore.imsSend("sip:" + strMyNumber + "@relay.eyeknow.app", "MESSAGE", "Test SIP MESSAGE to " + strMyNumber + ".");
                Map<String, Object> mapSms5Send = relayCoreCore.sms5Send(strMyNumber, "Test SMS to " + strMyNumber + " via the relay.");
                String str2 = "Sent to " + strMyNumber + ": MMS " + RelayJson.str(mapMmsSubmit, "status") + ", SIP MESSAGE " + RelayJson.str(mapImsSend, "status") + " (presence " + RelayJson.str(mapImsSend, "recipientPresence") + "), SMS " + RelayJson.str(mapSms5Send, "status") + " (" + RelayJson.lng(mapSms5Send, "segments", 1L) + " segment). Pulling inboxes…";
                syncNow(context);
                str = str2 + StringUtils.LF + inboxSummary(context);
            }
        } catch (Throwable th) {
            str = "Test failed: " + th.getMessage();
        }
        prefs(context).edit().putString("last_status", str).apply();
        if (cb != null) {
            cb.done(str);
        }
    }

    public static List<Stored> storedMessages(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            JSONArray jSONArray = new JSONArray(prefs(context).getString("stored_messages", "[]"));
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null) {
                    Stored stored = new Stored();
                    stored.kind = jSONObjectOptJSONObject.optString("kind");
                    stored.from = jSONObjectOptJSONObject.optString("from");
                    stored.body = jSONObjectOptJSONObject.optString(SceneStats.EL_BODY);
                    stored.time = jSONObjectOptJSONObject.optLong("time");
                    stored.mine = jSONObjectOptJSONObject.optBoolean("mine");
                    stored.id = jSONObjectOptJSONObject.optString("id");
                    stored.status = jSONObjectOptJSONObject.optString("status");
                    stored.error = jSONObjectOptJSONObject.optString("error");
                    stored.conversation = jSONObjectOptJSONObject.optString("conversation");
                    stored.route = jSONObjectOptJSONObject.optString("route");
                    stored.note = jSONObjectOptJSONObject.optString("note");
                    arrayList.add(stored);
                }
            }
        } catch (Throwable th) {
        }
        return arrayList;
    }

    private static void storeMessages(Context context, List<Stored> list) {
        try {
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            JSONArray jSONArray = new JSONArray(prefs(context).getString("stored_messages", "[]"));
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null) {
                    linkedHashMap.put(jSONObjectOptJSONObject.optString("key"), jSONObjectOptJSONObject);
                }
            }
            for (Stored stored : list) {
                String str = stored.id != null && !stored.id.isEmpty()
                        ? stored.kind + "|id|" + stored.id
                        : stored.kind + "|" + stored.from + "|" + stored.time + "|" + stored.body.hashCode();
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("key", str);
                jSONObject.put("kind", stored.kind);
                jSONObject.put("from", stored.from);
                jSONObject.put(SceneStats.EL_BODY, stored.body);
                jSONObject.put("time", stored.time);
                jSONObject.put("mine", stored.mine);
                jSONObject.put("id", stored.id == null ? "" : stored.id);
                jSONObject.put("status", stored.status == null ? "" : stored.status);
                jSONObject.put("error", stored.error == null ? "" : stored.error);
                jSONObject.put("conversation", stored.conversation == null ? "" : stored.conversation);
                jSONObject.put("route", stored.route == null ? "" : stored.route);
                jSONObject.put("note", stored.note == null ? "" : stored.note);
                linkedHashMap.put(str, jSONObject);
            }
            List arrayList = new ArrayList(linkedHashMap.values());
            arrayList.sort(new Comparator() { // from class: app.control.launcher.MmscIms$$ExternalSyntheticLambda2
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return Long.compare(((JSONObject) obj2).optLong("time"), ((JSONObject) obj).optLong("time"));
                }
            });
            if (arrayList.size() > 300) {
                arrayList = arrayList.subList(0, DeviceMeterReads.CPU_SAMPLE_DELAY_MS);
            }
            JSONArray jSONArray2 = new JSONArray();
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                jSONArray2.put((JSONObject) it.next());
            }
            prefs(context).edit().putString("stored_messages", jSONArray2.toString()).apply();
        } catch (Throwable th) {
        }
    }

    /** 3.386: store/update one entry
     *  (gateway sms_out/sms_in), keyed by
     *  envelope id so status updates land
     *  on the same bubble. */
    public static synchronized void storeOne(Context context, Stored stored) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(stored);
        storeMessages(context, arrayList);
    }

    /** 3.386: update delivery status by
     *  envelope id. False if unknown. */
    public static synchronized boolean updateStatus(Context context, String id, String status, String error) {
        if (id == null || id.isEmpty()) {
            return false;
        }
        for (Stored stored : storedMessages(context)) {
            if (id.equals(stored.id)) {
                stored.status = status == null ? "" : status;
                stored.error = error == null ? "" : error;
                storeOne(context, stored);
                return true;
            }
        }
        return false;
    }

    /** 3.390: clear stored relay/gateway mail. */
    public static int clearStoredMessages390(
            Context context) {
        int n = storedMessages(context).size();
        prefs(context).edit()
                .putString("stored_messages", "[]")
                .commit();
        return n;
    }

    public static void sendReply(Context context, final String str, final String str2, final String str3, final Cb cb) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.MmscIms$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                MmscIms.lambda$sendReply$3(applicationContext, str, str2, str3, cb);
            }
        }, "mmsc-ims-reply").start();
    }

    static /* synthetic */ void lambda$sendReply$3(Context context, String str, String str2, String str3, Cb cb) {
        String str4;
        Map<String, Object> mapSms5Send;
        String str5;
        String str6;
        try {
            RelayCore relayCoreCore = RelayClient.core(context);
            relayCoreCore.register();
            if ("ims".equals(str)) {
                relayCoreCore.imsRegister("control-phone");
                if (!str2.startsWith("sip:")) {
                    str6 = "sip:" + str2 + "@relay.eyeknow.app";
                } else {
                    str6 = str2;
                }
                mapSms5Send = relayCoreCore.imsSend(str6, "MESSAGE", str3);
            } else if ("mmsc".equals(str)) {
                mapSms5Send = relayCoreCore.mmsSubmit(str2, "", str3);
            } else {
                mapSms5Send = relayCoreCore.sms5Send(str2, str3);
            }
            Stored stored = new Stored();
            stored.kind = str;
            stored.from = str2;
            stored.body = str3;
            stored.time = System.currentTimeMillis();
            stored.mine = true;
            ArrayList arrayList = new ArrayList();
            arrayList.add(stored);
            storeMessages(context, arrayList);
            if ("ims".equals(str)) {
                str5 = "SIP message";
            } else {
                str5 = "mmsc".equals(str) ? "Control MMS" : "Control SMS";
            }
            str4 = "Sent via " + str5 + " (" + RelayJson.str(mapSms5Send, "status") + ").";
        } catch (Throwable th) {
            str4 = "Not sent: " + th.getMessage() + " Draft kept.";
        }
        if (cb != null) {
            cb.done(str4);
        }
    }

    public static void syncQuiet(Context context) {
        syncQuiet(context, null);
    }

    public static void syncQuiet(Context context, final Runnable runnable) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.MmscIms$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                MmscIms.lambda$syncQuiet$4(applicationContext, runnable);
            }
        }, "mmsc-ims-sync").start();
    }

    static /* synthetic */ void lambda$syncQuiet$4(Context context, Runnable runnable) {
        try {
            syncNow(context);
        } catch (Throwable th) {
        }
        if (runnable != null) {
            new Handler(Looper.getMainLooper()).post(runnable);
        }
    }

    private static synchronized void syncNow(Context context) throws Exception {
        RelayCore relayCoreCore = RelayClient.core(context);
        SharedPreferences sharedPreferencesPrefs = prefs(context);
        StringBuilder sb = new StringBuilder();
        String str = "";
        ArrayList arrayList = new ArrayList();
        List<Object> listArr = RelayJson.arr(relayCoreCore.mmsInbox().get("messages"));
        sb.append("MMS inbox: ").append(listArr.size());
        Iterator<Object> it = listArr.iterator();
        int i = 0;
        while (it.hasNext()) {
            Map<String, Object> mapObj = RelayJson.obj(it.next());
            Stored stored = new Stored();
            stored.kind = "mmsc";
            stored.from = RelayJson.str(mapObj, "from");
            StringBuilder sb2 = new StringBuilder(RelayJson.str(mapObj, "subject"));
            Iterator<Object> it2 = RelayJson.arr(mapObj.get("parts")).iterator();
            while (it2.hasNext()) {
                String str2 = RelayJson.str(RelayJson.obj(it2.next()), "text");
                if (!str2.isEmpty()) {
                    if (sb2.length() > 0) {
                        sb2.append(StringUtils.LF);
                    }
                    sb2.append(str2);
                }
            }
            stored.body = sb2.length() == 0 ? "Picture/group message" : sb2.toString();
            stored.time = RelayJson.lng(mapObj, "createdAtMs", System.currentTimeMillis());
            arrayList.add(stored);
            String str3 = RelayJson.str(mapObj, "id");
            if (!sharedPreferencesPrefs.getBoolean("seen_mms_" + str3, false)) {
                sharedPreferencesPrefs.edit().putBoolean("seen_mms_" + str3, true).apply();
                relayCoreCore.mmsReport(str3, "delivered");
                i++;
                str = "MMS from " + RelayJson.str(mapObj, "from") + ": " + RelayJson.str(mapObj, "subject");
            }
        }
        List<Object> listArr2 = RelayJson.arr(relayCoreCore.imsInbox().get("messages"));
        sb.append(" · SIP inbox: ").append(listArr2.size());
        Iterator<Object> it3 = listArr2.iterator();
        while (it3.hasNext()) {
            Map<String, Object> mapObj2 = RelayJson.obj(it3.next());
            Stored stored2 = new Stored();
            stored2.kind = "ims";
            stored2.from = RelayJson.str(mapObj2, "from");
            stored2.body = RelayJson.str(mapObj2, SceneStats.EL_BODY);
            stored2.time = RelayJson.lng(mapObj2, "createdAtMs", System.currentTimeMillis());
            arrayList.add(stored2);
            String str4 = RelayJson.str(mapObj2, "id");
            if (!sharedPreferencesPrefs.getBoolean("seen_sip_" + str4, false)) {
                sharedPreferencesPrefs.edit().putBoolean("seen_sip_" + str4, true).apply();
                relayCoreCore.imsAck(str4);
                i++;
                str = "SIP " + RelayJson.str(mapObj2, "method") + " from " + RelayJson.str(mapObj2, "from") + ": " + RelayJson.str(mapObj2, SceneStats.EL_BODY);
            }
        }
        List<Object> listArr3 = RelayJson.arr(relayCoreCore.sms5Inbox().get("messages"));
        sb.append(" · SMS inbox: ").append(listArr3.size());
        Iterator<Object> it4 = listArr3.iterator();
        while (it4.hasNext()) {
            Map<String, Object> mapObj3 = RelayJson.obj(it4.next());
            Stored stored3 = new Stored();
            stored3.kind = "sms5";
            stored3.from = RelayJson.str(mapObj3, "from");
            stored3.body = RelayJson.str(mapObj3, "text");
            stored3.time = RelayJson.lng(mapObj3, "createdAtMs", System.currentTimeMillis());
            arrayList.add(stored3);
            String str5 = RelayJson.str(mapObj3, "id");
            if (!sharedPreferencesPrefs.getBoolean("seen_sms5_" + str5, false)) {
                sharedPreferencesPrefs.edit().putBoolean("seen_sms5_" + str5, true).apply();
                relayCoreCore.sms5Ack(str5);
                i++;
                str = "SMS from " + RelayJson.str(mapObj3, "from") + ": " + RelayJson.str(mapObj3, "text");
            }
        }
        storeMessages(context, arrayList);
        if (!str.isEmpty()) {
            sb.append("\nLatest: ").append(str);
        }
        sharedPreferencesPrefs.edit().putString("inbox_summary", sb.toString()).apply();
        if (i > 0) {
            notifyIncoming(context, str);
        }
    }

    private static void notifyIncoming(Context context, String str) {
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            if (notificationManager == null) {
                return;
            }
            notificationManager.createNotificationChannel(new NotificationChannel("mmsc_ims", "Control number messages", 3));
            notificationManager.notify(9200, new Notification.Builder(context, "mmsc_ims").setSmallIcon(R.drawable.ic_notify_chat).setColor(Ui.alertColor()).setContentTitle("Message to your Control number").setContentText(str).setStyle(new Notification.BigTextStyle().bigText(str)).setAutoCancel(true).build());
        } catch (Throwable th) {
        }
    }
}
