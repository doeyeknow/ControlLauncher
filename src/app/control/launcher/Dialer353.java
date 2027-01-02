package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.BlockedNumberContract;
import android.provider.CallLog;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.InCallService;
import android.telecom.TelecomManager;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.353 Phone/dialer (Tim: Control set as phone
 * app in default apps; calls open in the existing
 * dialer/ring view; all phone options in our
 * settings window).
 *
 * No duplicate dialer: the ring Dialer submenu
 * (CircleMenuView parent 11) is THE dialer.
 * Contact Call, ACTION_DIAL tel: intents and
 * InCallService call events all route there.
 * Module phone_dialer OFF = prior behavior
 * (system dialer via ACTION_DIAL).
 *
 * Honest ceilings: ROLE_DIALER is granted by the
 * system role dialog, never by us; call log /
 * voicemail / blocked numbers need their
 * permissions (blocked list needs default-dialer);
 * carrier voicemail/forwarding/TTY/RTT live in
 * carrier/system settings -- we open those roads
 * and say so, never fake the state.
 */
public final class Dialer353 {

    private Dialer353() {
    }

    public static final String MARKER =
            "phone-dialer-3.353 phone-role-eligible-3.355 direct-call-no-chooser-3.357 incall-submenu-3.359";
    public static final String EXTRA_NUMBER =
            "control.dial_number_353";
    public static final String EXTRA_CALL_NUMBER =
            "control.call_number_357";
    public static final String PREF_KEYPAD_STYLE =
            "dialer_keypad_style_353";

    public static boolean enabled(Context ctx) {
        return Modules.isEnabled(ctx,
                Modules.PHONE_DIALER);
    }

    public static boolean regularKeypad(Context ctx) {
        try {
            return "regular".equals(ctx
                    .getSharedPreferences(
                            "control_prefs",
                            Context.MODE_PRIVATE)
                    .getString(PREF_KEYPAD_STYLE,
                            "ring"));
        } catch (Throwable t) {
            return false;
        }
    }

    /** Open the existing ring dialer, prefilled. */
    public static Intent ringIntent(Context ctx,
                                    String number) {
        Intent i = new Intent(ctx, MainActivity.class);
        i.putExtra(MainActivity.EXTRA_DIALER, true);
        if (number != null && !number.isEmpty()) {
            i.putExtra(EXTRA_NUMBER, number);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return i;
    }

    public static boolean isDefaultDialer(
            Context ctx) {
        try {
            TelecomManager tm = (TelecomManager)
                    ctx.getSystemService(
                            Context.TELECOM_SERVICE);
            return tm != null && ctx.getPackageName()
                    .equals(tm.getDefaultDialerPackage());
        } catch (Throwable t) {
            return false;
        }
    }

    /** 3.355 eligibility audit: plain DIAL (no
     *  data) + tel DIAL + InCallService resolve
     *  to this package, role available/held. */
    public static String eligibility(Context ctx) {
        try {
            android.content.pm.PackageManager pm =
                    ctx.getPackageManager();
            String pkg = ctx.getPackageName();
            boolean dialPlain = resolves(pm,
                    new Intent(Intent.ACTION_DIAL), pkg);
            boolean dialTel = resolves(pm,
                    new Intent(Intent.ACTION_DIAL,
                            Uri.parse("tel:123")), pkg);
            boolean viewTel = resolves(pm,
                    new Intent(Intent.ACTION_VIEW,
                            Uri.parse("tel:123")), pkg);
            Intent svc = new Intent(
                    "android.telecom.InCallService");
            svc.setPackage(pkg);
            boolean inCall = !pm.queryIntentServices(
                    svc, 0).isEmpty();
            boolean roleAvail = false;
            boolean roleHeld = false;
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager) ctx
                        .getSystemService(
                                Context.ROLE_SERVICE);
                if (rm != null) {
                    roleAvail = rm.isRoleAvailable(
                            RoleManager.ROLE_DIALER);
                    roleHeld = rm.isRoleHeld(
                            RoleManager.ROLE_DIALER);
                }
            }
            return "eligible dial=" + dialPlain
                    + " dialTel=" + dialTel
                    + " viewTel=" + viewTel
                    + " inCallSvc=" + inCall
                    + " roleAvail=" + roleAvail
                    + " roleHeld=" + roleHeld;
        } catch (Throwable t) {
            return "eligible check failed: " + t;
        }
    }

    private static boolean resolves(
            android.content.pm.PackageManager pm,
            Intent i, String pkg) {
        for (android.content.pm.ResolveInfo r :
                pm.queryIntentActivities(i, 0)) {
            if (r.activityInfo != null && pkg.equals(
                    r.activityInfo.packageName)) {
                return true;
            }
        }
        return false;
    }

    public static String roleStatus(Context ctx) {
        return MARKER + " · " + eligibility(ctx)
                + " · default phone app: "
                + (isDefaultDialer(ctx)
                        ? "Control (ROLE_DIALER held)"
                        : "not Control yet")
                + " · keypad: "
                + (regularKeypad(ctx)
                        ? "regular" : "ring")
                + " · module: "
                + (enabled(ctx) ? "on"
                        : "off (system dialer)")
                + " · call: " + callStateLine();
    }

    /** Settings road: ask the system for
     *  ROLE_DIALER; the system dialog decides. */
    public static void requestRole(Activity a) {
        try {
            if (isDefaultDialer(a)) {
                toast(a, "Control is already the "
                        + "default phone app.");
                return;
            }
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager)
                        a.getSystemService(
                                Context.ROLE_SERVICE);
                if (rm != null && rm.isRoleAvailable(
                        RoleManager.ROLE_DIALER)
                        && !rm.isRoleHeld(
                                RoleManager
                                        .ROLE_DIALER)) {
                    a.startActivityForResult(
                            rm.createRequestRoleIntent(
                                    RoleManager
                                            .ROLE_DIALER),
                            3531);
                    return;
                }
            }
            Intent i = new Intent(
                    TelecomManager
                            .ACTION_CHANGE_DEFAULT_DIALER);
            i.putExtra(TelecomManager
                    .EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,
                    a.getPackageName());
            a.startActivity(i);
        } catch (Throwable t) {
            toast(a, "Default phone app request "
                    + "failed: " + t
                    + " — Settings > Apps > Default "
                    + "apps > Phone app.");
        }
    }


    /** 3.357: place the call directly via Telecom.
     *  No ACTION_CALL intent, so Android never shows
     *  the "Complete action using Phone Calls /
     *  Voice" chooser tray. InCall UI is the ring
     *  dialer when Control holds ROLE_DIALER. */
    public static String placeCallDirect(
            Context ctx, String number) {
        if (number == null
                || number.replaceAll("\\D", "")
                        .isEmpty()) {
            return "No number to call.";
        }
        String clean = number.replaceAll(
                "[\\s\\-().]", "");
        boolean perm = ctx.checkSelfPermission(
                "android.permission.CALL_PHONE") == 0;
        if (!perm && !isDefaultDialer(ctx)) {
            promptCallAccess(ctx, clean);
            return "CALL_PHONE not granted and "
                    + "Control is not the default "
                    + "phone app yet — prompt shown, "
                    + "no chooser tray.";
        }
        try {
            TelecomManager tm = (TelecomManager)
                    ctx.getSystemService(
                            Context.TELECOM_SERVICE);
            if (tm == null) {
                return "No TelecomManager on this "
                        + "phone; call not placed.";
            }
            android.os.Bundle extras =
                    new android.os.Bundle();
            extras.putBoolean(TelecomManager
                    .EXTRA_START_CALL_WITH_SPEAKERPHONE,
                    false);
            tm.placeCall(Uri.fromParts(
                    "tel", clean, null), extras);
            StartupGuard.breadcrumb(ctx, MARKER
                    + " placeCall direct");
            try {
                ctx.startActivity(ringIntent(
                        ctx, clean));
            } catch (Throwable ignored) {
            }
            return "Calling " + clean
                    + " directly (Telecom, no "
                    + "chooser).";
        } catch (SecurityException se) {
            promptCallAccess(ctx, clean);
            return "Telecom refused (permission/"
                    + "role): " + se.getMessage()
                    + " — prompt shown.";
        } catch (Throwable t) {
            return "Call failed: " + t;
        }
    }

    private static void promptCallAccess(
            final Context ctx, final String number) {
        if (ctx instanceof Activity) {
            final Activity a = (Activity) ctx;
            try {
                new AlertDialog.Builder(a)
                    .setTitle("Place calls directly")
                    .setMessage("Control needs "
                        + "CALL_PHONE permission or "
                        + "the default Phone app role "
                        + "to place this call itself "
                        + "instead of Android showing "
                        + "the Phone Calls / Voice "
                        + "chooser.")
                    .setPositiveButton(
                        "Grant CALL_PHONE",
                        (d, w) -> {
                            try {
                                a.requestPermissions(
                                    new String[]{
                                    "android.permission"
                                    + ".CALL_PHONE"},
                                    3571);
                            } catch (Throwable t) {
                                toast(a, "Grant "
                                    + "failed: " + t);
                            }
                        })
                    .setNeutralButton(
                        isDefaultDialer(a) ? null
                                : "Set default Phone app",
                        (d, w) -> requestRole(a))
                    .setNegativeButton("Cancel", null)
                    .show();
                return;
            } catch (Throwable ignored) {
            }
        }
        toast(ctx, "Grant CALL_PHONE or set "
                + "Control as default Phone app "
                + "(Finder Settings > Phone) to "
                + "call directly.");
    }

    // ---- live call (InCallService) ----

    private static Call liveCall;
    private static InCall353 liveService;

    public static String callStateLine() {
        Call c = liveCall;
        if (c == null) return "none";
        String state;
        switch (c.getState()) {
            case Call.STATE_RINGING:
                state = "ringing"; break;
            case Call.STATE_DIALING:
                state = "dialing"; break;
            case Call.STATE_ACTIVE:
                state = "active"; break;
            case Call.STATE_HOLDING:
                state = "on hold"; break;
            case Call.STATE_DISCONNECTED:
                state = "ended"; break;
            default:
                state = "state " + c.getState();
        }
        String num = "";
        try {
            if (c.getDetails() != null
                    && c.getDetails().getHandle()
                            != null) {
                num = " " + c.getDetails()
                        .getHandle()
                        .getSchemeSpecificPart();
            }
        } catch (Throwable ignored) {
        }
        return state + num;
    }

    public static boolean inCall() {
        return liveCall != null;
    }

    public static void answer() {
        if (liveCall != null) {
            liveCall.answer(0);
        }
    }

    public static void rejectOrEnd() {
        Call c = liveCall;
        if (c == null) return;
        if (c.getState() == Call.STATE_RINGING) {
            c.reject(false, null);
        } else {
            c.disconnect();
        }
    }

    public static void setMuted(boolean muted) {
        if (liveService != null) {
            liveService.setMuted(muted);
        }
    }

    public static boolean muted() {
        return liveService != null
                && liveService.getCallAudioState()
                        != null
                && liveService.getCallAudioState()
                        .isMuted();
    }

    public static void toggleSpeaker() {
        if (liveService == null
                || liveService.getCallAudioState()
                        == null) {
            return;
        }
        int route = liveService.getCallAudioState()
                .getRoute();
        liveService.setAudioRoute(
                route == CallAudioState.ROUTE_SPEAKER
                        ? CallAudioState.ROUTE_EARPIECE
                        : CallAudioState.ROUTE_SPEAKER);
    }

    public static String callNumber() {
        Call c = liveCall;
        try {
            if (c != null && c.getDetails() != null
                    && c.getDetails().getHandle() != null) {
                String n = c.getDetails().getHandle()
                        .getSchemeSpecificPart();
                return n == null ? "" : n;
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    public static int callState() {
        return liveCall == null ? -1
                : liveCall.getState();
    }

    public static String callStateWord() {
        switch (callState()) {
            case Call.STATE_RINGING:
                return "Incoming call";
            case Call.STATE_DIALING:
                return "Calling…";
            case Call.STATE_ACTIVE:
                return "In call";
            case Call.STATE_HOLDING:
                return "On hold";
            case Call.STATE_CONNECTING:
                return "Connecting…";
            case Call.STATE_DISCONNECTED:
                return "Ended";
            default:
                return "Call";
        }
    }

    public static long callElapsedMs() {
        Call c = liveCall;
        try {
            if (c != null && c.getDetails() != null
                    && c.getDetails()
                            .getConnectTimeMillis() > 0) {
                return Math.max(0,
                        System.currentTimeMillis()
                        - c.getDetails()
                                .getConnectTimeMillis());
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    public static void toggleHold() {
        Call c = liveCall;
        if (c == null) return;
        try {
            if (c.getState() == Call.STATE_HOLDING) {
                c.unhold();
            } else {
                c.hold();
            }
        } catch (Throwable ignored) {
        }
    }

    public static boolean speakerOn() {
        return liveService != null
                && liveService.getCallAudioState()
                        != null
                && liveService.getCallAudioState()
                        .getRoute()
                        == CallAudioState.ROUTE_SPEAKER;
    }

    /** Add call: place second call, then merge
     *  into conference when both are live. */
    public static String addCall(Context ctx,
                                 String number) {
        String r = placeCallDirect(ctx, number);
        return r + " Use Merge in the in-call "
                + "ring once connected.";
    }

    public static String mergeCalls() {
        Call c = liveCall;
        if (c == null) return "No live call.";
        try {
            java.util.List<Call> conf =
                    c.getConferenceableCalls();
            if (conf == null || conf.isEmpty()) {
                return "No second call to merge yet "
                        + "— Add call first.";
            }
            c.conference(conf.get(0));
            return "Merging calls…";
        } catch (Throwable t) {
            return "Merge failed: " + t;
        }
    }

    public static void messageCaller(Context ctx) {
        String n = callNumber();
        try {
            Intent i = new Intent(
                    Intent.ACTION_SENDTO,
                    Uri.fromParts("smsto", n, null));
            if (!(ctx instanceof Activity)) {
                i.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(i);
        } catch (Throwable t) {
            toast(ctx, "Message failed: " + t);
        }
    }

    // 3.359 waveform: live MIC level (honest
    // source; far-end call audio is not exposed
    // to apps). Ring buffer of RMS levels.
    private static final float[] waveLevels =
            new float[48];
    private static volatile boolean waveRunning;
    private static String waveSource = "off";

    public static float[] waveLevels() {
        return waveLevels;
    }

    public static String waveSource() {
        return waveSource;
    }

    public static synchronized void startWave(
            Context ctx) {
        if (waveRunning) return;
        if (ctx.checkSelfPermission(
                "android.permission.RECORD_AUDIO")
                != 0) {
            waveSource = "mic permission off";
            return;
        }
        waveRunning = true;
        waveSource = "mic level";
        new Thread(() -> {
            android.media.AudioRecord rec = null;
            try {
                int rate = 16000;
                int min = android.media.AudioRecord
                        .getMinBufferSize(rate,
                                android.media.AudioFormat
                                        .CHANNEL_IN_MONO,
                                android.media.AudioFormat
                                        .ENCODING_PCM_16BIT);
                rec = new android.media.AudioRecord(
                        android.media.MediaRecorder
                                .AudioSource
                                .VOICE_COMMUNICATION,
                        rate,
                        android.media.AudioFormat
                                .CHANNEL_IN_MONO,
                        android.media.AudioFormat
                                .ENCODING_PCM_16BIT,
                        Math.max(min, 4096));
                if (rec.getState()
                        != android.media.AudioRecord
                                .STATE_INITIALIZED) {
                    waveSource = "mic unavailable "
                            + "during call";
                    waveRunning = false;
                    return;
                }
                rec.startRecording();
                short[] buf = new short[1024];
                int idx = 0;
                while (waveRunning && inCall()) {
                    int n = rec.read(buf, 0,
                            buf.length);
                    if (n <= 0) continue;
                    double sum = 0;
                    for (int i = 0; i < n; i++) {
                        sum += (double) buf[i]
                                * buf[i];
                    }
                    double rms = Math.sqrt(sum / n)
                            / 32768.0;
                    synchronized (waveLevels) {
                        System.arraycopy(waveLevels,
                                1, waveLevels, 0,
                                waveLevels.length - 1);
                        waveLevels[waveLevels.length
                                - 1] = (float) Math.min(
                                        1.0, rms * 4.0);
                    }
                    idx++;
                }
            } catch (Throwable t) {
                waveSource = "mic unavailable: "
                        + t.getClass()
                                .getSimpleName();
            } finally {
                waveRunning = false;
                if (rec != null) {
                    try { rec.stop(); }
                    catch (Throwable ignored) { }
                    try { rec.release(); }
                    catch (Throwable ignored) { }
                }
            }
        }, "incall-wave359").start();
    }

    public static void stopWave() {
        waveRunning = false;
    }

    /** Add-contact intent prefilled with number;
     *  photo can be added in the editor. */
    public static Intent addContactIntent(
            String number) {
        Intent i = new Intent(
                Intent.ACTION_INSERT);
        i.setType("vnd.android.cursor.dir/contact");
        if (number != null && !number.isEmpty()) {
            i.putExtra("phone", number);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    public static void addContact(Context ctx) {
        try {
            ctx.startActivity(
                    addContactIntent(callNumber()));
        } catch (Throwable t) {
            toast(ctx, "Add contact failed: " + t);
        }
    }

    /** DTMF from either keypad style. */
    public static void dtmf(char digit) {
        if (liveCall != null) {
            liveCall.playDtmfTone(digit);
            liveCall.stopDtmfTone();
        }
    }

    /** System binds this only when Control holds
     *  ROLE_DIALER. Call events open the existing
     *  ring dialer view. */
    public static final class InCall353
            extends InCallService {
        @Override public void onCallAdded(Call call) {
            super.onCallAdded(call);
            liveCall = call;
            liveService = this;
            try {
                call.registerCallback(
                        new Call.Callback() {
                    @Override public void
                            onStateChanged(Call c,
                                           int state) {
                        StartupGuard.breadcrumb(
                                InCall353.this,
                                MARKER + " state "
                                + callStateLine());
                        try {
                            startActivity(ringIntent(
                                    InCall353.this,
                                    null));
                        } catch (Throwable ignored) {
                        }
                    }
                });
            } catch (Throwable ignored) {
            }
            StartupGuard.breadcrumb(this, MARKER
                    + " call-added " + callStateLine());
            try {
                startActivity(ringIntent(this, null));
            } catch (Throwable ignored) {
            }
        }

        @Override public void onCallRemoved(
                Call call) {
            super.onCallRemoved(call);
            if (liveCall == call) {
                liveCall = null;
            }
            CallRecord359.onCallEnded(this);
            stopWave();
            postCallAddContact359(this, call);
            StartupGuard.breadcrumb(this, MARKER
                    + " call-removed");
        }
    }

    private static void postCallAddContact359(Context ctx359, Call call) {
        try {
            String num = "";
            if (call.getDetails() != null
                    && call.getDetails().getHandle()
                            != null) {
                num = call.getDetails().getHandle()
                        .getSchemeSpecificPart();
            }
            if (num == null || num.isEmpty()) return;
            // Known-contact check via lookup.
            Uri lookup = Uri.withAppendedPath(
                    android.provider.ContactsContract
                            .PhoneLookup
                            .CONTENT_FILTER_URI,
                    Uri.encode(num));
            try (Cursor c = ctx359.getContentResolver()
                    .query(lookup, new String[]{
                            android.provider
                                    .ContactsContract
                                    .PhoneLookup
                                    .DISPLAY_NAME},
                            null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    return; // already a contact
                }
            } catch (Throwable ignored) {
            }
            android.app.NotificationManager nm =
                    (android.app.NotificationManager)
                            ctx359.getSystemService(
                                    Context
                                    .NOTIFICATION_SERVICE);
            if (nm == null) return;
            String channel = "control_calls359";
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(
                        new android.app
                                .NotificationChannel(
                                channel, "Calls",
                                android.app
                                        .NotificationManager
                                        .IMPORTANCE_DEFAULT));
            }
            android.app.PendingIntent pi =
                    android.app.PendingIntent
                            .getActivity(ctx359, 3593,
                                    addContactIntent(num),
                                    android.app.PendingIntent
                                            .FLAG_UPDATE_CURRENT
                                    | android.app
                                            .PendingIntent
                                            .FLAG_IMMUTABLE);
            android.app.Notification n =
                    new android.app.Notification
                            .Builder(ctx359, channel)
                            .setSmallIcon(android.R
                                    .drawable
                                    .sym_call_outgoing)
                            .setContentTitle(
                                    "Add contact?")
                            .setContentText(num
                                    + " is not in "
                                    + "contacts. Tap to "
                                    + "add (number "
                                    + "prefilled, add "
                                    + "photo there).")
                            .setContentIntent(pi)
                            .setAutoCancel(true)
                            .build();
            nm.notify(3593, n);
        } catch (Throwable ignored) {
        }
    }

    // ---- recents / call log ----

    public static void showRecents(
            final Activity a) {
        if (a.checkSelfPermission(
                "android.permission.READ_CALL_LOG")
                != 0) {
            dialog(a, "Recents / call log",
                    "READ_CALL_LOG is not granted, "
                    + "so Control cannot read the "
                    + "call log yet. Grant Phone / "
                    + "Call log permission in "
                    + "Settings > Apps > Control > "
                    + "Permissions, then reopen "
                    + "Recents.");
            return;
        }
        final List<String[]> rows = new ArrayList<>();
        try (Cursor c = a.getContentResolver().query(
                CallLog.Calls.CONTENT_URI,
                new String[]{CallLog.Calls.NUMBER,
                        CallLog.Calls.CACHED_NAME,
                        CallLog.Calls.TYPE,
                        CallLog.Calls.DATE,
                        CallLog.Calls.DURATION},
                null, null,
                CallLog.Calls.DATE + " DESC")) {
            while (c != null && c.moveToNext()
                    && rows.size() < 50) {
                rows.add(new String[]{
                        c.getString(0),
                        c.getString(1),
                        String.valueOf(c.getInt(2)),
                        String.valueOf(c.getLong(3)),
                        String.valueOf(c.getLong(4))});
            }
        } catch (Throwable t) {
            dialog(a, "Recents / call log",
                    "Call log read failed: " + t);
            return;
        }
        if (rows.isEmpty()) {
            dialog(a, "Recents / call log",
                    "No calls in the call log.");
            return;
        }
        String[] labels = new String[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            String kind = "1".equals(r[2])
                    ? "in" : "2".equals(r[2])
                    ? "out" : "3".equals(r[2])
                    ? "missed" : r[2];
            labels[i] = (r[1] != null
                    && !r[1].isEmpty()
                    ? r[1] + " · " : "")
                    + r[0] + " · " + kind
                    + " · " + r[4] + "s";
        }
        new AlertDialog.Builder(a)
                .setTitle("Recents — tap for detail")
                .setItems(labels, (d, which) ->
                        callDetail(a,
                                rows.get(which)))
                .setNegativeButton("Close", null)
                .show();
    }

    private static void callDetail(
            final Activity a, final String[] r) {
        new AlertDialog.Builder(a)
                .setTitle(r[1] != null
                        && !r[1].isEmpty()
                        ? r[1] : r[0])
                .setMessage("Number: " + r[0]
                        + "\nDuration: " + r[4] + "s"
                        + "\nDate: "
                        + new java.util.Date(
                                Long.parseLong(r[3])))
                .setPositiveButton("Call back",
                        (d, w) -> toast(a,
                                placeCallDirect(a,
                                        r[0])))
                .setNeutralButton("Block / report",
                        (d, w) -> blockNumber(a, r[0]))
                .setNegativeButton("Close", null)
                .show();
    }

    public static void blockNumber(Activity a,
                                   String number) {
        if (!isDefaultDialer(a)) {
            dialog(a, "Block / report",
                    "Blocking needs Control to be "
                    + "the default phone app "
                    + "(system rule). Set it in "
                    + "Finder Settings > Phone > "
                    + "Default phone app first.");
            return;
        }
        try {
            android.content.ContentValues v =
                    new android.content.ContentValues();
            v.put(BlockedNumberContract
                    .BlockedNumbers
                    .COLUMN_ORIGINAL_NUMBER, number);
            a.getContentResolver().insert(
                    BlockedNumberContract
                            .BlockedNumbers.CONTENT_URI,
                    v);
            toast(a, "Blocked " + number);
        } catch (Throwable t) {
            dialog(a, "Block / report",
                    "Block failed: " + t);
        }
    }

    public static void showBlocked(Activity a) {
        if (!isDefaultDialer(a)) {
            dialog(a, "Blocked numbers",
                    "The blocked list is readable "
                    + "only by the default phone "
                    + "app. Set Control in Finder "
                    + "Settings > Phone > Default "
                    + "phone app first.");
            return;
        }
        List<String> nums = new ArrayList<>();
        try (Cursor c = a.getContentResolver().query(
                BlockedNumberContract.BlockedNumbers
                        .CONTENT_URI,
                new String[]{BlockedNumberContract
                        .BlockedNumbers
                        .COLUMN_ORIGINAL_NUMBER},
                null, null, null)) {
            while (c != null && c.moveToNext()) {
                nums.add(c.getString(0));
            }
        } catch (Throwable t) {
            dialog(a, "Blocked numbers",
                    "Read failed: " + t);
            return;
        }
        dialog(a, "Blocked numbers",
                nums.isEmpty() ? "None blocked."
                        : String.join("\n", nums));
    }

    // ---- voicemail / forwarding / accessibility ----

    public static void showVoicemail(Activity a) {
        // Visual voicemail is carrier-provisioned;
        // honest road: carrier voicemail number /
        // system voicemail settings.
        String vm = null;
        try {
            android.telephony.TelephonyManager tm =
                    (android.telephony
                            .TelephonyManager)
                            a.getSystemService(
                                    Context
                                    .TELEPHONY_SERVICE);
            if (tm != null) {
                vm = tm.getVoiceMailNumber();
            }
        } catch (Throwable ignored) {
        }
        final String number = vm;
        new AlertDialog.Builder(a)
                .setTitle("Voicemail")
                .setMessage("Visual voicemail list/"
                        + "play/delete is carrier-"
                        + "provisioned and not "
                        + "exposed to Control here. "
                        + "Carrier voicemail: "
                        + (number == null
                                ? "number not reported "
                                  + "by carrier/SIM"
                                : number))
                .setPositiveButton(
                        "Call voicemail",
                        (d, w) -> {
                            if (number != null) {
                                toast(a,
                                    placeCallDirect(a,
                                            number));
                            } else {
                                toast(a, "No carrier "
                                        + "voicemail "
                                        + "number "
                                        + "reported.");
                            }
                        })
                .setNeutralButton(
                        "Voicemail settings",
                        (d, w) -> openSystem(a,
                                "android.settings"
                                + ".CALL_SETTINGS"))
                .setNegativeButton("Close", null)
                .show();
    }

    public static void showForwarding(Activity a) {
        new AlertDialog.Builder(a)
                .setTitle("Call forwarding")
                .setMessage("Forwarding is a "
                        + "carrier supplementary "
                        + "service; Control opens "
                        + "the system call settings "
                        + "where the carrier state "
                        + "lives. It is not faked "
                        + "here.")
                .setPositiveButton(
                        "Open call settings",
                        (d, w) -> openSystem(a,
                                "android.settings"
                                + ".CALL_SETTINGS"))
                .setNegativeButton("Close", null)
                .show();
    }

    public static void showAccessibility(Activity a) {
        new AlertDialog.Builder(a)
                .setTitle("Phone accessibility")
                .setMessage("TTY mode and RTT "
                        + "(real-time text) are "
                        + "carrier/device call "
                        + "settings. Control opens "
                        + "system call/accessibility "
                        + "settings; state is read "
                        + "there, not invented here.")
                .setPositiveButton(
                        "Call settings",
                        (d, w) -> openSystem(a,
                                "android.settings"
                                + ".CALL_SETTINGS"))
                .setNeutralButton(
                        "Accessibility settings",
                        (d, w) -> openSystem(a,
                                android.provider
                                .Settings
                                .ACTION_ACCESSIBILITY_SETTINGS))
                .setNegativeButton("Close", null)
                .show();
    }

    private static void openSystem(Activity a,
                                   String action) {
        try {
            a.startActivity(new Intent(action));
        } catch (Throwable t) {
            toast(a, "Could not open: " + t);
        }
    }

    private static void dialog(Activity a,
                               String title,
                               String msg) {
        new AlertDialog.Builder(a)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton("OK", null)
                .show();
    }

    private static void toast(Context ctx,
                              String msg) {
        Toast.makeText(ctx, msg,
                Toast.LENGTH_LONG).show();
    }
}
