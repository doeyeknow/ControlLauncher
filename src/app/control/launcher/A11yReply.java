/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public final class A11yReply {
    private static final String PREFS = "a11y_reply";

    public interface Cb {
        void done(String str);
    }

    private A11yReply() {
    }

    public static boolean enabled(Context context, String str) {
        return str != null && context.getSharedPreferences(PREFS, 0).getBoolean(str, false);
    }

    public static void setEnabled(Context context, String str, boolean z) {
        context.getSharedPreferences(PREFS, 0).edit().putBoolean(str, z).apply();
        OwnLog.log(context, "Accessibility reply", (z ? "Enabled" : "Disabled") + " for " + str);
    }

    public static String warning() {
        return "Accessibility reply is fragile: it drives the other app's screen, so redesigns can break it. Screen must be on and unlocked. It stops on any unexpected screen and never handles passwords or codes. The app opens in a pop-up workspace (or on a second display when one is attached — Android won't let a non-system app host another app on a hidden virtual display) and is minimized back to Control Messages after a verified send.";
    }

    public static void reply(Context context, String str, String str2, String str3, String str4, String str5, Cb cb) {
        reply(context, str, str2, str3, str4, str5, false, cb);
    }

    public static void reply(Context context, String str, String str2, String str3, String str4, String str5, Intent intent, Cb cb) {
        replyInternal(context, str, str2, str3, str4, str5, false, intent, cb);
    }

    public static void reply(Context context, String str, String str2, String str3, String str4, String str5, boolean z, Cb cb) {
        replyInternal(context, str, str2, str3, str4, str5, z, null, cb);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r14v0, types: [app.control.launcher.A11yReply$$ExternalSyntheticLambda5, java.util.function.Consumer] */
    /* JADX WARN: Type inference failed for: r4v10 */
    /* JADX WARN: Type inference failed for: r4v11 */
    /* JADX WARN: Type inference failed for: r4v12 */
    /* JADX WARN: Type inference failed for: r4v13 */
    /* JADX WARN: Type inference failed for: r4v14 */
    /* JADX WARN: Type inference failed for: r4v15 */
    /* JADX WARN: Type inference failed for: r4v16 */
    /* JADX WARN: Type inference failed for: r4v3 */
    /* JADX WARN: Type inference failed for: r4v4 */
    /* JADX WARN: Type inference failed for: r4v5, types: [java.util.function.Consumer] */
    /* JADX WARN: Type inference failed for: r4v6 */
    /* JADX WARN: Type inference failed for: r4v7 */
    /* JADX WARN: Type inference failed for: r4v8 */
    /* JADX WARN: Type inference failed for: r4v9 */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 2 */
    private static void replyInternal(Context context, final String str, final String str2, final String str3, final String str4, String str5, final boolean z, final Intent intent, final Cb cb) {
        boolean z2 = false;
        String str6 = "";
        boolean zLaunch;
        String str7;
        final Context applicationContext = context.getApplicationContext();
        final Handler handler2 = new Handler(Looper.getMainLooper());
        final Consumer<String> r14 = new Consumer<String>() { // from class: app.control.launcher.A11yReply$$ExternalSyntheticLambda5
            @Override // java.util.function.Consumer
            public final void accept(String obj) {
                A11yReply.lambda$replyInternal$1(applicationContext, str2, str3, cb, handler2, obj);
            }
        };
        if (!enabled(applicationContext, str)) {
            r14.accept("Not enabled for " + str2 + " — turn on the per-app toggle first.");
            return;
        }
        PowerManager powerManager = (PowerManager) applicationContext.getSystemService("power");
        KeyguardManager keyguardManager = (KeyguardManager) applicationContext.getSystemService("keyguard");
        if (powerManager == null || !powerManager.isInteractive()) {
            r14.accept("Stopped: screen is off. Accessibility reply needs screen on.");
            return;
        }
        if (keyguardManager != null && keyguardManager.isKeyguardLocked()) {
            r14.accept("Stopped: phone is locked. Unlock first.");
            return;
        }
        final RecentsKeyService recentsKeyServiceInstance = RecentsKeyService.instance();
        if (recentsKeyServiceInstance == null) {
            r14.accept("Stopped: Control accessibility service is not running. Enable it in Accessibility settings.");
            return;
        }
        // M2: register soup (r4/r5/r6/r7/handler) collapsed per 3.294 smali:
        // consumer is always r14, handler always handler2; both PendingIntent
        // sends failing leaves opened=false/via="" so share/launch roads run
        // (jadx fall-through wrongly set opened=true there).
        try {
            NotificationReplyActions.Held held = NotificationReplyActions.get(str5);
            if (held != null && held.contentIntent != null) {
                try {
                    try {
                        held.contentIntent.send(applicationContext, 0, null, null, null, null, InstalledApps.replyWorkspaceOptions(applicationContext));
                    } catch (Exception e) {
                        held.contentIntent.send();
                    }
                    str6 = "notification thread link (pop-up workspace)";
                    z2 = true;
                } catch (Exception e2) {
                    z2 = false;
                    str6 = "";
                }
            }
        } catch (Exception e4) {
            z2 = false;
            str6 = "";
        }
        if (!z2) {
            try {
                Intent intent2 = new Intent("android.intent.action.SEND");
                intent2.setType("text/plain");
                intent2.setPackage(str);
                try {
                    intent2.putExtra("android.intent.extra.TEXT", str4);
                    intent2.addFlags(268435456);
                    if (intent2.resolveActivity(applicationContext.getPackageManager()) != null) {
                        try {
                            applicationContext.startActivity(intent2, InstalledApps.replyWorkspaceOptions(applicationContext));
                        } catch (Exception e5) {
                            applicationContext.startActivity(intent2);
                        }
                        str6 = "share intent (text pre-filled, pop-up workspace)";
                        z2 = true;
                    }
                } catch (Exception e6) {
                }
            } catch (Exception e7) {
            }
        }
        if (z2) {
            str7 = str6;
        } else {
            try {
                zLaunch = InstalledApps.launchWithOptions(applicationContext, str, InstalledApps.replyWorkspaceOptions(applicationContext));
            } catch (Exception e8) {
                zLaunch = false;
            }
            if (!zLaunch) {
                zLaunch = InstalledApps.launch(applicationContext, str);
            }
            z2 = zLaunch;
            str7 = "app launch (pop-up workspace)";
        }
        if (!z2) {
            r14.accept("Stopped: could not open " + str2 + ".");
            return;
        }
        final long jCurrentTimeMillis = System.currentTimeMillis() + 25000;
        final boolean[] zArr = {false};
        final boolean[] zArr2 = {false};
        final boolean[] zArr3 = {false};
        final boolean[] zArr4 = {false};
        final int[] iArr = {0};
        final int[] iArr2 = {0};
        final ClipData[] clipDataArr = {null};
        final String[] strArr = {""};
        final boolean[] zArr5 = {false};
        final int[] iArr3 = {0};
        final int[] iArr4 = {0};
        final int[] iArr5 = {0};
        final String[] strArr2 = {""};
        final boolean[] zArr6 = {false};
        final long jCurrentTimeMillis2 = System.currentTimeMillis();
        final Runnable[] runnableArr = new Runnable[1];
        final Handler handler3 = handler2;
        final String str9 = str7;
        runnableArr[0] = new Runnable() { // from class: app.control.launcher.A11yReply$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                A11yReply.lambda$replyInternal$4(jCurrentTimeMillis, r14, str2, str9, recentsKeyServiceInstance, str, zArr5, zArr6, jCurrentTimeMillis2, applicationContext, handler3, runnableArr, zArr4, str3, zArr3, iArr, clipDataArr, iArr2, zArr, zArr2, strArr, str4, iArr3, strArr2, iArr4, iArr5, z, intent);
            }
        };
        handler3.postDelayed(runnableArr[0], WalkieMode.TEXT_MIN_RTT_MS);
    }

    static /* synthetic */ void lambda$replyInternal$1(Context context, String str, String str2, final Cb cb, Handler handler, final String str3) {
        OwnLog.log(context, "Accessibility reply", str + " / " + str2 + ": " + str3);
        if (cb != null) {
            handler.post(new Runnable() { // from class: app.control.launcher.A11yReply$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    cb.done(str3);
                }
            });
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r8v0, types: [android.content.ClipData[]] */
    /* JADX WARN: Type inference failed for: r8v1 */
    /* JADX WARN: Type inference failed for: r8v8 */
    static /* synthetic */ void lambda$replyInternal$4(long j, final Consumer consumer, final String str, final String str2, RecentsKeyService recentsKeyService, String str3, boolean[] zArr, boolean[] zArr2, long j2, final Context context, final Handler handler, final Runnable[] runnableArr, boolean[] zArr3, String str4, boolean[] zArr4, int[] iArr, ClipData[] clipDataArr, int[] iArr2, boolean[] zArr5, boolean[] zArr6, String[] strArr, String str5, int[] iArr3, String[] strArr2, int[] iArr4, int[] iArr5, boolean z, Intent intent) {
        int i;
        boolean zPerformAction;
        String str6;
        AccessibilityNodeInfo accessibilityNodeInfoFindRecipient;
        AccessibilityNodeInfo accessibilityNodeInfoClickable;
        AccessibilityNodeInfo accessibilityNodeInfo;
        String str7;
        AccessibilityNodeInfo accessibilityNodeInfoClickable2;
        String str8 = "Stopped: "; // M2: split from ClipData[] register reuse; clipDataArr param used directly below
        try {
            if (System.currentTimeMillis() > j) {
                consumer.accept("Stopped: timed out waiting for " + str + " screen via " + str2 + ". Nothing was sent blindly.");
                return;
            }
            AccessibilityNodeInfo rootInActiveWindow = recentsKeyService.getRootInActiveWindow();
            try {
                if (rootInActiveWindow == null || rootInActiveWindow.getPackageName() == null || !str3.equals(rootInActiveWindow.getPackageName().toString())) {
                    if (!zArr[0] && !zArr2[0] && System.currentTimeMillis() - j2 > 6000) {
                        zArr2[0] = true;
                        OwnLog.log(context, "Accessibility reply", str + ": pop-up workspace never appeared; relaunching fullscreen.");
                        InstalledApps.launch(context, str3);
                    }
                    handler.postDelayed(runnableArr[0], 600L);
                    return;
                }
                zArr[0] = true;
                ArrayList arrayList = new ArrayList();
                collect(rootInActiveWindow, arrayList, 0);
                Iterator it = arrayList.iterator();
                while (it.hasNext()) {
                    if (((AccessibilityNodeInfo) it.next()).isPassword()) {
                        consumer.accept("Stopped: " + str + " is showing a password field. Nothing entered.");
                        return;
                    }
                }
                Pick pickFindCompose = findCompose(arrayList, recentsKeyService);
                AccessibilityNodeInfo accessibilityNodeInfo2 = pickFindCompose.node;
                if (pickFindCompose.ambiguous) {
                    consumer.accept("Stopped: two possible message fields in " + str + " (" + pickFindCompose.desc + ") — refusing to guess. Nothing entered.");
                    return;
                }
                if (zArr3[0]) {
                    i = 3;
                } else {
                    AccessibilityNodeInfo accessibilityNodeInfoFindRecipient2 = findRecipient(arrayList, accessibilityNodeInfo2, recentsKeyService);
                    if (accessibilityNodeInfoFindRecipient2 != null && accessibilityNodeInfo2 == null && label(accessibilityNodeInfoFindRecipient2).contains("search")) {
                        accessibilityNodeInfo = null;
                    } else {
                        accessibilityNodeInfo = accessibilityNodeInfoFindRecipient2;
                    }
                    String strRecipientValue = recipientValue(context, str4);
                    if (accessibilityNodeInfo != null && strRecipientValue != null && !strRecipientValue.isEmpty() && !recipientAlreadyHas(accessibilityNodeInfo, str4, strRecipientValue)) {
                        if (zArr4[0]) {
                            i = 3;
                        } else {
                            try {
                                if (iArr[0] > 0 && fieldHolds(accessibilityNodeInfo, strRecipientValue)) {
                                    zArr4[0] = true;
                                    restoreClip(context, clipDataArr);
                                    OwnLog.log(context, "Accessibility reply", str + ": recipient number '" + strRecipientValue + "' verified in field (" + describe(accessibilityNodeInfo) + ", attempt " + iArr[0] + ")");
                                    i = 3;
                                } else {
                                    if (iArr[0] >= 3) {
                                        restoreClip(context, clipDataArr);
                                        consumer.accept("Stopped: could not enter recipient '" + strRecipientValue + "' in " + str + " — field " + describe(accessibilityNodeInfo) + " still holds '" + String.valueOf(accessibilityNodeInfo.getText() == null ? "" : accessibilityNodeInfo.getText()) + "' after focus+set-text, click+set-text, and clipboard paste. Nothing sent.");
                                        return;
                                    }
                                    int i2 = iArr[0] + 1;
                                    iArr[0] = i2;
                                    boolean zEnterRecipientText = enterRecipientText(context, accessibilityNodeInfo, strRecipientValue, i2, clipDataArr);
                                    if (i2 == 1) {
                                        str7 = "focus+set-text";
                                    } else {
                                        str7 = i2 == 2 ? "click+set-text" : "clipboard paste";
                                    }
                                    OwnLog.log(context, "Accessibility reply", str + ": recipient entry attempt " + i2 + " road=" + str7 + " acted=" + zEnterRecipientText + " value='" + strRecipientValue + "' field=" + describe(accessibilityNodeInfo));
                                    handler.postDelayed(runnableArr[0], 800L);
                                    return;
                                }
                            } catch (Exception e) {
                                consumer.accept(str8 + e.getMessage());
                                return;
                            }
                        }
                        if (zArr4[0]) {
                            AccessibilityNodeInfo accessibilityNodeInfoFindSuggestion = findSuggestion(arrayList, str4, strRecipientValue);
                            if (accessibilityNodeInfoFindSuggestion != null && (accessibilityNodeInfoClickable2 = clickable(accessibilityNodeInfoFindSuggestion)) != null && accessibilityNodeInfoClickable2.performAction(16)) {
                                zArr3[0] = true;
                                OwnLog.log(context, "Accessibility reply", str + ": recipient suggestion tapped for '" + strRecipientValue + "'");
                                handler.postDelayed(runnableArr[0], 900L);
                                return;
                            }
                            iArr2[0] = iArr2[0] + 1;
                            if (accessibilityNodeInfo2 != null && iArr2[0] > 4) {
                                zArr3[0] = true;
                                OwnLog.log(context, "Accessibility reply", str + ": no suggestion row; recipient '" + strRecipientValue + "' stands as typed, proceeding to compose.");
                            } else if (iArr2[0] > 10) {
                                consumer.accept("Stopped: " + str + " recipient '" + strRecipientValue + "' entered and verified, but no matching contact suggestion and no compose field appeared. Message was NOT put in the recipient box.");
                                return;
                            } else {
                                handler.postDelayed(runnableArr[0], 800L);
                                return;
                            }
                        }
                    } else {
                        i = 3;
                        if (accessibilityNodeInfo != null || accessibilityNodeInfo2 != null) {
                            zArr3[0] = true;
                        }
                    }
                }
                if (accessibilityNodeInfo2 == null && !zArr5[0]) {
                    AccessibilityNodeInfo accessibilityNodeInfoFindByText = findByText(arrayList, str4);
                    if (accessibilityNodeInfoFindByText == null || (accessibilityNodeInfoClickable = clickable(accessibilityNodeInfoFindByText)) == null || !accessibilityNodeInfoClickable.performAction(16)) {
                        handler.postDelayed(runnableArr[0], 700L);
                        return;
                    } else {
                        zArr5[0] = true;
                        handler.postDelayed(runnableArr[0], 900L);
                        return;
                    }
                }
                if (accessibilityNodeInfo2 == null) {
                    handler.postDelayed(runnableArr[0], 700L);
                    return;
                }
                if (!zArr6[0]) {
                    strArr[0] = pickFindCompose.desc;
                    OwnLog.log(context, "Accessibility reply", str + ": compose field chosen " + pickFindCompose.desc);
                    CharSequence text = accessibilityNodeInfo2.getText();
                    str6 = str5;
                    // M2: 3.294 smali inserts unless the field already holds the
                    // exact text; jadx skipped insertion whenever text was
                    // non-null and inverted the recipient null check below.
                    if (text == null || !str6.equals(text.toString())) {
                        Bundle bundle2 = new Bundle();
                        bundle2.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", str6);
                        if (!accessibilityNodeInfo2.performAction(2097152, bundle2)) {
                            consumer.accept("Stopped: reply field in " + str + " refused text insertion.");
                            return;
                        }
                    }
                    accessibilityNodeInfoFindRecipient = findRecipient(arrayList, accessibilityNodeInfo2, recentsKeyService);
                    if (accessibilityNodeInfoFindRecipient != null && accessibilityNodeInfoFindRecipient.getText() != null && str6.equals(accessibilityNodeInfoFindRecipient.getText().toString())) {
                        Bundle bundle = new Bundle();
                        bundle.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", "");
                        accessibilityNodeInfoFindRecipient.performAction(2097152, bundle);
                        consumer.accept("Stopped: text landed in the recipient box in " + str + " — cleared it, nothing sent.");
                        return;
                    }
                    zArr6[0] = true;
                    handler.postDelayed(runnableArr[0], 600L);
                    return;
                }
                if (iArr3[0] == 0) {
                    Pick pickFindSendScored = findSendScored(arrayList, accessibilityNodeInfo2, recentsKeyService);
                    strArr2[0] = pickFindSendScored.desc;
                    OwnLog.log(context, "Accessibility reply", str + ": send candidates " + pickFindSendScored.desc);
                    if (pickFindSendScored.node == null) {
                        OwnLog.log(context, "Accessibility reply", str + ": no send button scored; keyboard roads next.");
                        iArr3[0] = 2;
                        handler.postDelayed(runnableArr[0], 300L);
                        return;
                    }
                    Rect rect = new Rect();
                    pickFindSendScored.node.getBoundsInScreen(rect);
                    iArr4[0] = rect.centerX();
                    iArr5[0] = rect.centerY();
                    AccessibilityNodeInfo accessibilityNodeInfoClickable3 = clickable(pickFindSendScored.node);
                    OwnLog.log(context, "Accessibility reply", str + ": send road 1 ACTION_CLICK on " + describe(pickFindSendScored.node) + " acted=" + (accessibilityNodeInfoClickable3 != null && accessibilityNodeInfoClickable3.performAction(16)));
                    iArr3[0] = 1;
                    handler.postDelayed(runnableArr[0], 1100L);
                    return;
                }
                AccessibilityNodeInfo accessibilityNodeInfo3 = findCompose(arrayList, recentsKeyService).node;
                boolean z2 = accessibilityNodeInfo3 == null || accessibilityNodeInfo3.getText() == null || accessibilityNodeInfo3.getText().length() == 0 || !str5.equals(accessibilityNodeInfo3.getText().toString().trim());
                if (accessibilityNodeInfo3 != null && accessibilityNodeInfo3.getText() != null && accessibilityNodeInfo3.getText().toString().trim().equals(str5.trim())) {
                    z2 = false;
                }
                if (z2) {
                    try {
                        SentReplies.add(context, "a11y", "", str3, str, "", "", str5, SentReplies.SENT, 0);
                    } catch (Exception e2) {
                    }
                    final String strSendRoadName = sendRoadName(iArr3[0]);
                    minimizeAndReturn(context, str3, str, handler, z, intent, new Consumer() { // from class: app.control.launcher.A11yReply$$ExternalSyntheticLambda2
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            consumer.accept("Sent via " + str2 + " + accessibility in " + str + " (" + strSendRoadName + ", field cleared, verified). " + ((String) obj));
                        }
                    });
                    return;
                }
                int i3 = i;
                if (iArr3[0] >= 5) {
                    consumer.accept("Stopped: text inserted in " + str + " but no send road verified (button click, gesture tap, IME enter, Enter, Shift+Enter). Candidates: " + strArr2[0] + " Text is in the field — review and send manually. App left open.");
                    return;
                }
                iArr3[0] = iArr3[0] + 1;
                int i4 = iArr3[0];
                OwnLog.log(context, "Accessibility reply", str + ": send road " + i4 + StringUtils.SPACE + sendRoadName(i4) + " trying.");
                if (i4 == 2) {
                    OwnLog.log(context, "Accessibility reply", str + ": gesture tap at " + iArr4[0] + "," + iArr5[0] + " dispatched=" + gestureTap(recentsKeyService, iArr4[0], iArr5[0]));
                    handler.postDelayed(runnableArr[0], 1100L);
                    return;
                }
                if (i4 == i3) {
                    try {
                        accessibilityNodeInfo2.performAction(1);
                        if (Build.VERSION.SDK_INT < 30) {
                            zPerformAction = false;
                        } else {
                            zPerformAction = accessibilityNodeInfo2.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId());
                        }
                    } catch (Exception e3) {
                        zPerformAction = false;
                    }
                    OwnLog.log(context, "Accessibility reply", str + ": IME enter acted=" + zPerformAction);
                    handler.postDelayed(runnableArr[0], 1100L);
                    return;
                }
                final boolean z3 = i4 == 5;
                new Thread(new Runnable() { // from class: app.control.launcher.A11yReply$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        A11yReply.lambda$replyInternal$3(z3, context, str, handler, runnableArr);
                    }
                }).start();
            } catch (Exception e4) {
                // M2: shared catch tail in 3.294 smali reports the stop;
                // jadx dropped the accept call, leaving the poll dead-silent.
                consumer.accept(str8 + e4.getMessage());
            }
        } catch (Exception e5) {
            consumer.accept(str8 + e5.getMessage());
        }
    }

    static /* synthetic */ void lambda$replyInternal$3(boolean z, Context context, String str, Handler handler, Runnable[] runnableArr) {
        String string;
        ShellBridgeClient.Response responseInputKey;
        StringBuilder sbAppend;
        try {
            if (!z) {
                responseInputKey = BridgeControl.inputKey(context, BridgeControl.ORIGIN_UI, 66, "Enter");
            } else {
                responseInputKey = BridgeControl.inputShiftEnter(context, BridgeControl.ORIGIN_UI);
            }
            if (responseInputKey == null) {
                string = "no bridge reply";
            } else {
                if (responseInputKey.ok) {
                    sbAppend = new StringBuilder().append("ok: ").append(responseInputKey.text);
                } else {
                    sbAppend = new StringBuilder().append("refused: ").append(responseInputKey.error);
                }
                string = sbAppend.toString();
            }
        } catch (Exception e) {
            string = "error: " + e.getMessage();
        }
        OwnLog.log(context, "Accessibility reply", str + ": bridge " + (z ? "Shift+Enter" : "Enter") + " -> " + string);
        handler.postDelayed(runnableArr[0], 1100L);
    }

    private static void minimizeAndReturn(final Context context, final String str, final String str2, final Handler handler, final boolean z, final Intent intent, final Consumer<String> consumer) {
        new Thread(new Runnable() { // from class: app.control.launcher.A11yReply$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                A11yReply.lambda$minimizeAndReturn$6(z, intent, str, str2, context, handler, consumer);
            }
        }).start();
    }

    static /* synthetic */ void lambda$minimizeAndReturn$6(final boolean z, final Intent intent, String str, String str2, final Context context, Handler handler, final Consumer consumer) {
        String str3;
        PrivilegedHelperClient.Result resultMoveTaskToBack;
        final String str4;
        if (z) {
            str3 = "Home";
        } else {
            str3 = intent != null ? "the thread" : "Control Messages";
        }
        try {
            resultMoveTaskToBack = PrivilegedHelperClient.moveTaskToBack(str);
        } catch (Exception e) {
            resultMoveTaskToBack = null;
        }
        if (resultMoveTaskToBack == null || !resultMoveTaskToBack.ok) {
            str4 = "Back " + (z ? "on " : "in ") + str3 + " (" + str2 + " backgrounded; minimize road said: " + (resultMoveTaskToBack == null ? "no helper reply" : resultMoveTaskToBack.message) + ").";
        } else {
            str4 = str2 + " minimized, back " + (z ? "on " : "in ") + str3 + ".";
        }
        OwnLog.log(context, "Accessibility reply", str2 + " post-send minimize: " + str4);
        handler.post(new Runnable() { // from class: app.control.launcher.A11yReply$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                A11yReply.lambda$minimizeAndReturn$5(z, context, intent, consumer, str4);
            }
        });
    }

    static /* synthetic */ void lambda$minimizeAndReturn$5(boolean z, Context context, Intent intent, Consumer consumer, String str) {
        try {
            if (z) {
                Intent intent2 = new Intent(context, (Class<?>) MainActivity.class);
                intent2.putExtra(MainActivity.EXTRA_PAGE, 1);
                intent2.addFlags(872546304);
                context.startActivity(intent2);
            } else if (intent != null) {
                InstalledApps.startFloatingWindow(context, intent);
            } else {
                MessagesActivity.openFloating(context);
            }
        } catch (Exception e) {
        }
        consumer.accept(str);
    }

    private static void collect(AccessibilityNodeInfo accessibilityNodeInfo, List<AccessibilityNodeInfo> list, int i) {
        if (accessibilityNodeInfo == null || i > 25 || list.size() > 800) {
            return;
        }
        list.add(accessibilityNodeInfo);
        for (int i2 = 0; i2 < accessibilityNodeInfo.getChildCount(); i2++) {
            collect(accessibilityNodeInfo.getChild(i2), list, i + 1);
        }
    }

    static final class Pick {
        boolean ambiguous;
        String desc = "";
        AccessibilityNodeInfo node;

        Pick() {
        }
    }

    private static String label(AccessibilityNodeInfo accessibilityNodeInfo) {
        String viewIdResourceName;
        try {
            viewIdResourceName = accessibilityNodeInfo.getViewIdResourceName() == null ? "" : accessibilityNodeInfo.getViewIdResourceName();
        } catch (Exception e) {
            viewIdResourceName = "";
        }
        return (String.valueOf(accessibilityNodeInfo.getHintText() == null ? "" : accessibilityNodeInfo.getHintText()) + StringUtils.SPACE + String.valueOf(accessibilityNodeInfo.getContentDescription() != null ? accessibilityNodeInfo.getContentDescription() : "") + StringUtils.SPACE + viewIdResourceName).toLowerCase();
    }

    private static boolean isRecipientLabel(String str) {
        return str.contains("recipient") || str.contains("search") || str.contains("name or") || str.contains("phone") || str.contains(AudioKeyListenActivity.EXPECT_CONTACT) || str.contains("e-mail") || str.contains("email") || str.contains("subject") || str.contains("add people") || str.contains("username") || str.matches(".*\\bto\\b.*") || str.contains("to_field") || str.contains("tofield") || str.contains(SubscriptionService.EXTRA_NUMBER);
    }

    private static boolean editable(AccessibilityNodeInfo accessibilityNodeInfo) {
        return accessibilityNodeInfo.isEditable() || (accessibilityNodeInfo.getClassName() == null ? "" : accessibilityNodeInfo.getClassName().toString()).contains("EditText");
    }

    private static String describe(AccessibilityNodeInfo accessibilityNodeInfo) {
        Rect rect = new Rect();
        accessibilityNodeInfo.getBoundsInScreen(rect);
        return "[hint='" + String.valueOf(accessibilityNodeInfo.getHintText() == null ? "" : accessibilityNodeInfo.getHintText()) + "' id='" + safeId(accessibilityNodeInfo) + "' bounds=" + rect.toShortString() + "]";
    }

    private static String safeId(AccessibilityNodeInfo accessibilityNodeInfo) {
        try {
            String viewIdResourceName = accessibilityNodeInfo.getViewIdResourceName();
            return viewIdResourceName == null ? "" : viewIdResourceName;
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean isRecipientFieldLabel(String str) {
        return str.contains("recipient") || str.contains("name or") || str.contains("phone") || str.contains(AudioKeyListenActivity.EXPECT_CONTACT) || str.contains("add people") || str.contains("username") || str.matches(".*\\bto\\b.*") || str.contains("to_field") || str.contains("tofield") || str.contains(SubscriptionService.EXTRA_NUMBER);
    }

    private static AccessibilityNodeInfo findRecipient(List<AccessibilityNodeInfo> list, AccessibilityNodeInfo accessibilityNodeInfo, RecentsKeyService recentsKeyService) {
        int i;
        for (AccessibilityNodeInfo accessibilityNodeInfo2 : list) {
            if (editable(accessibilityNodeInfo2) && isRecipientFieldLabel(label(accessibilityNodeInfo2))) {
                return accessibilityNodeInfo2;
            }
        }
        if (accessibilityNodeInfo != null) {
            try {
                i = recentsKeyService.getResources().getDisplayMetrics().heightPixels;
            } catch (Exception e) {
                i = 0;
            }
            for (AccessibilityNodeInfo accessibilityNodeInfo3 : list) {
                if (editable(accessibilityNodeInfo3) && accessibilityNodeInfo3 != accessibilityNodeInfo && !accessibilityNodeInfo3.isPassword()) {
                    Rect rect = new Rect();
                    accessibilityNodeInfo3.getBoundsInScreen(rect);
                    if (i > 0 && rect.centerY() < ((double) i) * 0.32d) {
                        return accessibilityNodeInfo3;
                    }
                }
            }
            return null;
        }
        return null;
    }

    private static String digits(String str) {
        return str == null ? "" : str.replaceAll("[^0-9]", "");
    }

    private static boolean recipientAlreadyHas(AccessibilityNodeInfo accessibilityNodeInfo, String str, String str2) {
        CharSequence text = accessibilityNodeInfo.getText();
        if (text == null || text.toString().trim().isEmpty()) {
            return false;
        }
        return fieldHolds(accessibilityNodeInfo, str2) || (str != null && text.toString().trim().equalsIgnoreCase(str.trim()));
    }

    private static boolean fieldHolds(AccessibilityNodeInfo accessibilityNodeInfo, String str) {
        CharSequence text = accessibilityNodeInfo.getText();
        if (text == null || str == null) {
            return false;
        }
        String strTrim = text.toString().trim();
        if (strTrim.equalsIgnoreCase(str.trim())) {
            return true;
        }
        String strDigits = digits(strTrim);
        String strDigits2 = digits(str);
        return strDigits2.length() >= 7 && strDigits.contains(strDigits2);
    }

    private static boolean enterRecipientText(Context context, AccessibilityNodeInfo accessibilityNodeInfo, String str, int i, ClipData[] clipDataArr) {
        try {
            if (i == 1) {
                accessibilityNodeInfo.performAction(1);
                Bundle bundle = new Bundle();
                bundle.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", str);
                return accessibilityNodeInfo.performAction(2097152, bundle);
            }
            if (i == 2) {
                AccessibilityNodeInfo accessibilityNodeInfoClickable = clickable(accessibilityNodeInfo);
                if (accessibilityNodeInfoClickable != null) {
                    accessibilityNodeInfoClickable.performAction(16);
                }
                accessibilityNodeInfo.performAction(1);
                Bundle bundle2 = new Bundle();
                bundle2.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", str);
                return accessibilityNodeInfo.performAction(2097152, bundle2);
            }
            ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService("clipboard");
            if (clipboardManager == null) {
                return false;
            }
            if (clipDataArr[0] == null && clipboardManager.hasPrimaryClip()) {
                clipDataArr[0] = clipboardManager.getPrimaryClip();
            }
            clipboardManager.setPrimaryClip(ClipData.newPlainText("recipient", str));
            AccessibilityNodeInfo accessibilityNodeInfoClickable2 = clickable(accessibilityNodeInfo);
            if (accessibilityNodeInfoClickable2 != null) {
                accessibilityNodeInfoClickable2.performAction(16);
            }
            accessibilityNodeInfo.performAction(1);
            return accessibilityNodeInfo.performAction(32768);
        } catch (Exception e) {
            return false;
        }
    }

    private static void restoreClip(Context context, ClipData[] clipDataArr) {
        if (clipDataArr[0] == null) {
            return;
        }
        try {
            ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService("clipboard");
            if (clipboardManager != null) {
                clipboardManager.setPrimaryClip(clipDataArr[0]);
            }
        } catch (Exception e) {
        }
        clipDataArr[0] = null;
    }

    private static String recipientValue(Context context, String str) {
        if (str == null || str.trim().isEmpty()) {
            return str;
        }
        String strTrim = str.trim();
        if (strTrim.replaceAll("[^0-9]", "").length() >= 7 && strTrim.replaceAll("[0-9+()\\- .]", "").isEmpty()) {
            return strTrim;
        }
        Matcher matcher = Pattern.compile("\\+?\\d[\\d()\\- .]{6,}\\d").matcher(strTrim);
        if (matcher.find() && digits(matcher.group()).length() >= 7) {
            return matcher.group().trim();
        }
        try {
            for (SystemContacts.Contact contact : RingPreload.contacts(context)) {
                if (contact.name != null && contact.name.equalsIgnoreCase(strTrim) && contact.phone != null && !contact.phone.isEmpty()) {
                    return contact.phone;
                }
            }
            for (JSONObject jSONObject : Profile.contactList(context)) {
                if (jSONObject != null && strTrim.equalsIgnoreCase(jSONObject.optString(FinderChrome.SORT_NAME, "")) && !jSONObject.optString("phone", "").isEmpty()) {
                    return jSONObject.optString("phone", "");
                }
            }
            String lowerCase = strTrim.toLowerCase();
            for (SystemContacts.Contact contact2 : RingPreload.contacts(context)) {
                if (contact2.name != null && contact2.phone != null && !contact2.phone.isEmpty()) {
                    String lowerCase2 = contact2.name.toLowerCase();
                    if (!lowerCase2.contains(lowerCase) && !lowerCase.contains(lowerCase2)) {
                    }
                    return contact2.phone;
                }
            }
            for (JSONObject jSONObject2 : Profile.contactList(context)) {
                if (jSONObject2 != null && !jSONObject2.optString("phone", "").isEmpty()) {
                    String lowerCase3 = jSONObject2.optString(FinderChrome.SORT_NAME, "").toLowerCase();
                    if (!lowerCase3.isEmpty() && (lowerCase3.contains(lowerCase) || lowerCase.contains(lowerCase3))) {
                        return jSONObject2.optString("phone", "");
                    }
                }
            }
        } catch (Exception e) {
        }
        OwnLog.log(context, "Accessibility reply", "No phone number resolvable for '" + strTrim + "'; entering the name in the recipient box.");
        return strTrim;
    }

    private static AccessibilityNodeInfo findSuggestion(List<AccessibilityNodeInfo> list, String str, String str2) {
        CharSequence text;
        if (str == null) {
            str = "";
        }
        String lowerCase = str.toLowerCase();
        if (str2 == null) {
            str2 = "";
        }
        String strReplaceAll = str2.replaceAll("[^0-9]", "");
        for (AccessibilityNodeInfo accessibilityNodeInfo : list) {
            if (!editable(accessibilityNodeInfo) && (text = accessibilityNodeInfo.getText()) != null) {
                String lowerCase2 = text.toString().trim().toLowerCase();
                if (!lowerCase2.isEmpty() && ((!lowerCase.isEmpty() && (lowerCase2.contains(lowerCase) || lowerCase.contains(lowerCase2))) || (!strReplaceAll.isEmpty() && strReplaceAll.length() >= 7 && lowerCase2.replaceAll("[^0-9]", "").contains(strReplaceAll)))) {
                    return accessibilityNodeInfo;
                }
            }
        }
        return null;
    }

    private static Pick findCompose(List<AccessibilityNodeInfo> list, RecentsKeyService recentsKeyService) {
        int i;
        int i2 = 0; // M2: outer-catch road leaves width unset in jadx; 0 = unknown, matches i=0 height road
        Rect rect;
        AccessibilityNodeInfo accessibilityNodeInfo;
        AccessibilityNodeInfo accessibilityNodeInfo2;
        int i3;
        boolean z;
        boolean z2;
        boolean z3;
        Pick pick = new Pick();
        try {
            DisplayMetrics displayMetrics = recentsKeyService.getResources().getDisplayMetrics();
            i = displayMetrics.heightPixels;
            try {
                i2 = displayMetrics.widthPixels;
            } catch (Exception e) {
                i2 = 0;
            }
        } catch (Exception e2) {
            i = 0;
        }
        AccessibilityNodeInfo accessibilityNodeInfoFindSend = findSend(list);
        if (accessibilityNodeInfoFindSend != null) {
            rect = new Rect();
            accessibilityNodeInfoFindSend.getBoundsInScreen(rect);
        } else {
            rect = null;
        }
        StringBuilder sb = new StringBuilder();
        int i4 = -99;
        int i5 = -99;
        AccessibilityNodeInfo accessibilityNodeInfo3 = null;
        AccessibilityNodeInfo accessibilityNodeInfo4 = null;
        for (AccessibilityNodeInfo accessibilityNodeInfo5 : list) {
            if (!editable(accessibilityNodeInfo5)) {
                accessibilityNodeInfo = accessibilityNodeInfo3;
                accessibilityNodeInfo2 = accessibilityNodeInfo4;
            } else if (accessibilityNodeInfo5.isPassword()) {
                accessibilityNodeInfo = accessibilityNodeInfo3;
                accessibilityNodeInfo2 = accessibilityNodeInfo4;
            } else {
                String strLabel = label(accessibilityNodeInfo5);
                if (isRecipientLabel(strLabel)) {
                    sb.append(" excluded-recipient").append(describe(accessibilityNodeInfo5));
                    accessibilityNodeInfo = accessibilityNodeInfo3;
                    accessibilityNodeInfo2 = accessibilityNodeInfo4;
                } else {
                    if (strLabel.contains("message") || strLabel.contains("reply") || strLabel.contains(KeyInvite.KIND_CHAT) || strLabel.contains("type a message") || strLabel.contains("write") || strLabel.contains("say something") || strLabel.contains("compose") || strLabel.contains("texting")) {
                        i3 = 4;
                        z = true;
                    } else {
                        i3 = 0;
                        z = false;
                    }
                    Rect rect2 = new Rect();
                    accessibilityNodeInfo5.getBoundsInScreen(rect2);
                    if (i <= 0) {
                        accessibilityNodeInfo = accessibilityNodeInfo3;
                        accessibilityNodeInfo2 = accessibilityNodeInfo4;
                    } else {
                        boolean z4 = z;
                        accessibilityNodeInfo = accessibilityNodeInfo3;
                        accessibilityNodeInfo2 = accessibilityNodeInfo4;
                        double d = i;
                        if (rect2.centerY() > 0.62d * d) {
                            i3 += 3;
                            z3 = true;
                        } else {
                            if (rect2.centerY() > 0.5d * d) {
                                i3++;
                            }
                            z3 = z4;
                        }
                        boolean z5 = z3;
                        if (rect2.centerY() < d * 0.28d) {
                            i3 -= 4;
                        }
                        if (i2 <= 0 || rect2.width() <= ((double) i2) * 0.45d) {
                            z = z5;
                        } else {
                            i3++;
                            z = z5;
                        }
                    }
                    if (rect != null && Math.abs(rect2.centerY() - rect.centerY()) < Math.max(rect2.height(), rect.height())) {
                        i3 += 3;
                        z = true;
                    }
                    if (accessibilityNodeInfo5.isMultiLine()) {
                        i3 += 2;
                        z2 = true;
                    } else {
                        z2 = z;
                    }
                    sb.append(" cand").append(describe(accessibilityNodeInfo5)).append(" score=").append(i3);
                    if (z2) {
                        if (i3 > i4) {
                            i5 = i4;
                            accessibilityNodeInfo3 = accessibilityNodeInfo5;
                            accessibilityNodeInfo4 = accessibilityNodeInfo;
                            i4 = i3;
                        } else if (i3 > i5) {
                            i5 = i3;
                            accessibilityNodeInfo4 = accessibilityNodeInfo5;
                            accessibilityNodeInfo3 = accessibilityNodeInfo;
                        } else {
                            accessibilityNodeInfo3 = accessibilityNodeInfo;
                            accessibilityNodeInfo4 = accessibilityNodeInfo2;
                        }
                    }
                }
            }
            accessibilityNodeInfo3 = accessibilityNodeInfo;
            accessibilityNodeInfo4 = accessibilityNodeInfo2;
        }
        AccessibilityNodeInfo accessibilityNodeInfo6 = accessibilityNodeInfo3;
        AccessibilityNodeInfo accessibilityNodeInfo7 = accessibilityNodeInfo4;
        pick.desc = "bestScore=" + i4 + String.valueOf(sb);
        if (accessibilityNodeInfo6 == null || i4 < 3) {
            pick.node = null;
            return pick;
        }
        if (accessibilityNodeInfo7 != null && i5 >= 3 && i4 - i5 < 2) {
            pick.ambiguous = true;
            pick.node = null;
            return pick;
        }
        pick.node = accessibilityNodeInfo6;
        pick.desc = describe(accessibilityNodeInfo6) + " score=" + i4 + String.valueOf(sb);
        return pick;
    }

    private static String sendRoadName(int i) {
        switch (i) {
            case 1:
                return "send button tap";
            case 2:
                return "gesture tap on send button";
            case 3:
                return "IME enter action";
            case 4:
                return "Enter key";
            case 5:
                return "Shift+Enter";
            default:
                return "send road " + i;
        }
    }

    private static boolean gestureTap(RecentsKeyService recentsKeyService, int i, int i2) {
        try {
            Path path = new Path();
            path.moveTo(i, i2);
            return recentsKeyService.dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path, 0L, 80L)).build(), null, null);
        } catch (Exception e) {
            return false;
        }
    }

    private static String nodeLabel(AccessibilityNodeInfo accessibilityNodeInfo) {
        return (String.valueOf(accessibilityNodeInfo.getContentDescription() == null ? "" : accessibilityNodeInfo.getContentDescription()) + StringUtils.SPACE + String.valueOf(accessibilityNodeInfo.getText() != null ? accessibilityNodeInfo.getText() : "") + StringUtils.SPACE + safeId(accessibilityNodeInfo)).trim().toLowerCase();
    }

    private static AccessibilityNodeInfo findSend(List<AccessibilityNodeInfo> list) {
        for (AccessibilityNodeInfo accessibilityNodeInfo : list) {
            if (nodeLabel(accessibilityNodeInfo).contains("send")) {
                return accessibilityNodeInfo;
            }
        }
        return null;
    }

    private static Pick findSendScored(List<AccessibilityNodeInfo> list, AccessibilityNodeInfo accessibilityNodeInfo, RecentsKeyService recentsKeyService) {
        int i;
        int i2 = 0; // M2: outer-catch road leaves width unset in jadx; 0 = unknown, matches i=0 height road
        Rect rect;
        String[] strArr;
        int i3;
        AccessibilityNodeInfo accessibilityNodeInfo2;
        Rect rect2;
        Iterator<AccessibilityNodeInfo> it;
        Pick pick;
        int i4;
        boolean z;
        int i5;
        boolean z2;
        Pick pick2 = new Pick();
        try {
            DisplayMetrics displayMetrics = recentsKeyService.getResources().getDisplayMetrics();
            i = displayMetrics.heightPixels;
            try {
                i2 = displayMetrics.widthPixels;
            } catch (Exception e) {
                i2 = 0;
            }
        } catch (Exception e2) {
            i = 0;
        }
        AccessibilityNodeInfo accessibilityNodeInfo3 = null;
        if (accessibilityNodeInfo == null) {
            rect = null;
        } else {
            rect = new Rect();
            accessibilityNodeInfo.getBoundsInScreen(rect);
        }
        String[] strArr2 = {"attach", "emoji", "emoticon", "mic", "microphone", WalkieMode.STORE_VOICE, "camera", "photo", FinderChrome.VIEW_GALLERY, "gif", "sticker", "add file", "plus", "back", "call", "video", "more option", "menu", "search", "settings", "delete", "close", "keyboard", "dictat", "record", "location", "contact card", "schedule"};
        StringBuilder sb = new StringBuilder();
        Iterator<AccessibilityNodeInfo> it2 = list.iterator();
        int i6 = -99;
        while (it2.hasNext()) {
            AccessibilityNodeInfo next = it2.next();
            if (editable(next)) {
                strArr = strArr2;
                i3 = i;
                accessibilityNodeInfo2 = accessibilityNodeInfo3;
                rect2 = rect;
                it = it2;
                pick = pick2;
            } else if (next.isVisibleToUser()) {
                Rect rect3 = new Rect();
                next.getBoundsInScreen(rect3);
                if (rect3.width() <= 0) {
                    strArr = strArr2;
                    i3 = i;
                    accessibilityNodeInfo2 = accessibilityNodeInfo3;
                    rect2 = rect;
                    it = it2;
                    pick = pick2;
                } else if (rect3.height() <= 0) {
                    strArr = strArr2;
                    i3 = i;
                    accessibilityNodeInfo2 = accessibilityNodeInfo3;
                    rect2 = rect;
                    it = it2;
                    pick = pick2;
                } else {
                    if (i2 > 0) {
                        i4 = i;
                        if (rect3.width() > ((double) i2) * 0.6d) {
                            i3 = i4;
                            strArr = strArr2;
                            accessibilityNodeInfo2 = accessibilityNodeInfo3;
                            rect2 = rect;
                            it = it2;
                            pick = pick2;
                        }
                    } else {
                        i4 = i;
                    }
                    String strNodeLabel = nodeLabel(next);
                    String string = next.getClassName() == null ? "" : next.getClassName().toString();
                    int i7 = 0;
                    while (true) {
                        if (i7 >= 28) {
                            z = false;
                            break;
                        }
                        if (strNodeLabel.contains(strArr2[i7])) {
                            z = true;
                            break;
                        }
                        i7++;
                    }
                    if (z) {
                        i3 = i4;
                        strArr = strArr2;
                        accessibilityNodeInfo2 = accessibilityNodeInfo3;
                        rect2 = rect;
                        it = it2;
                        pick = pick2;
                    } else {
                        if (strNodeLabel.contains("send")) {
                            i5 = 9;
                            z2 = true;
                        } else {
                            i5 = 0;
                            z2 = false;
                        }
                        if (string.contains("Button") || string.contains("ImageView")) {
                            i5 += 2;
                            z2 = true;
                        }
                        int i8 = clickable(next) != null ? i5 + 2 : i5 - 4;
                        int i9 = next.isEnabled() ? i8 + 2 : i8 - 7;
                        if (rect == null) {
                            strArr = strArr2;
                            it = it2;
                            pick = pick2;
                        } else {
                            boolean z3 = z2;
                            strArr = strArr2;
                            it = it2;
                            pick = pick2;
                            if (Math.abs(rect3.centerY() - rect.centerY()) >= ((double) Math.max(rect3.height(), rect.height())) * 1.2d) {
                                z2 = z3;
                            } else {
                                i9 += 4;
                                z2 = true;
                            }
                            if (rect3.centerX() > rect.centerX()) {
                                i9 += 3;
                            }
                            if (rect3.left >= rect.right - 8) {
                                i9 += 2;
                            }
                            if (rect3.centerX() < rect.left) {
                                i9 -= 5;
                            }
                        }
                        if (i4 > 0) {
                            i3 = i4;
                            accessibilityNodeInfo2 = accessibilityNodeInfo3;
                            rect2 = rect;
                            if (rect3.centerY() > ((double) i3) * 0.55d) {
                                i9 += 2;
                            }
                        } else {
                            i3 = i4;
                            accessibilityNodeInfo2 = accessibilityNodeInfo3;
                            rect2 = rect;
                        }
                        if (rect3.width() < ((double) i2) * 0.25d && rect3.height() < ((double) i3) * 0.15d) {
                            i9++;
                        }
                        if (z2) {
                            sb.append(" cand").append(describe(next)).append(" cls=").append(string).append(" label='").append(strNodeLabel).append("'").append(" score=").append(i9);
                            if (i9 > i6) {
                                accessibilityNodeInfo3 = next;
                                i6 = i9;
                            } else {
                                accessibilityNodeInfo3 = accessibilityNodeInfo2;
                            }
                            rect = rect2;
                            pick2 = pick;
                            i = i3;
                            strArr2 = strArr;
                            it2 = it;
                        }
                    }
                }
            } else {
                strArr = strArr2;
                i3 = i;
                accessibilityNodeInfo2 = accessibilityNodeInfo3;
                rect2 = rect;
                it = it2;
                pick = pick2;
            }
            accessibilityNodeInfo3 = accessibilityNodeInfo2;
            rect = rect2;
            pick2 = pick;
            i = i3;
            strArr2 = strArr;
            it2 = it;
        }
        Pick pick3 = pick2;
        AccessibilityNodeInfo accessibilityNodeInfo4 = accessibilityNodeInfo3;
        pick3.desc = "bestScore=" + i6 + String.valueOf(sb);
        if (accessibilityNodeInfo4 != null && i6 >= 11) {
            pick3.node = accessibilityNodeInfo4;
            pick3.desc = describe(accessibilityNodeInfo4) + " score=" + i6 + String.valueOf(sb);
        }
        return pick3;
    }

    private static AccessibilityNodeInfo findByText(List<AccessibilityNodeInfo> list, String str) {
        if (str == null || str.isEmpty()) {
            return null;
        }
        for (AccessibilityNodeInfo accessibilityNodeInfo : list) {
            CharSequence text = accessibilityNodeInfo.getText();
            if (text != null && str.equalsIgnoreCase(text.toString().trim())) {
                return accessibilityNodeInfo;
            }
        }
        return null;
    }

    private static AccessibilityNodeInfo clickable(AccessibilityNodeInfo accessibilityNodeInfo) {
        while (accessibilityNodeInfo != null) {
            if (accessibilityNodeInfo.isClickable()) {
                return accessibilityNodeInfo;
            }
            accessibilityNodeInfo = accessibilityNodeInfo.getParent();
        }
        return null;
    }
}
