/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;

public final class OneTimeCodes {
    private static final long PENDING_MS = 300000;
    private static String pendingCode;
    private static long pendingExpiresAt;
    private static final Pattern GROUPED = Pattern.compile("(?<!\\d)\\d(?:[ -]\\d){3,7}(?!\\d)");
    private static final Pattern GROUPED_PAIRS = Pattern.compile("(?<!\\d)\\d{1,4}(?:[ -]\\d{1,4}){1,3}(?!\\d)");
    private static final Pattern PLAIN = Pattern.compile("(?<!\\d)\\d{4,8}(?!\\d)");
    private static final String[] KEYWORDS = {"one-time", "one time", "verification code", "verify code", "security code", "login code", "sign-in code", "signin code", "authentication code", "confirmation code", "passcode", "otp", "your code", "code is", "enter code", "use code", "verification", "verify", "code"};

    private OneTimeCodes() {
    }

    public static boolean enabled(Context context) {
        try {
            return Prefs.get(context).getBoolean(Prefs.KEY_MESSAGES_AUTO_COPY_OTP, true);
        } catch (Throwable th) {
            return true;
        }
    }

    public static boolean handleText(Context context, CharSequence charSequence, CharSequence charSequence2) {
        if (context == null || !enabled(context)) {
            return false;
        }
        String strExtract = extract(((charSequence == null ? "" : charSequence.toString()) + StringUtils.SPACE + (charSequence2 == null ? "" : charSequence2.toString())).trim());
        if (strExtract == null) {
            return false;
        }
        copyToClipboard(context, strExtract);
        synchronized (OneTimeCodes.class) {
            pendingCode = strExtract;
            pendingExpiresAt = System.currentTimeMillis() + 300000;
        }
        return true;
    }

    static String extract(String str) {
        int iAbs;
        int iAbs2;
        String strGroup = null;
        if (str == null || str.isEmpty()) {
            return null;
        }
        String lowerCase = str.toLowerCase(Locale.US);
        int i = -1;
        for (String str2 : KEYWORDS) {
            int iIndexOf = lowerCase.indexOf(str2);
            if (iIndexOf >= 0 && (i < 0 || iIndexOf < i)) {
                i = iIndexOf;
            }
        }
        if (i < 0) {
            return null;
        }
        Matcher matcher = GROUPED.matcher(str);
        int i2 = Integer.MAX_VALUE;
        while (matcher.find()) {
            String strReplaceAll = matcher.group().replaceAll("[^0-9]", "");
            if (strReplaceAll.length() >= 4 && strReplaceAll.length() <= 8 && (iAbs2 = Math.abs(matcher.start() - i)) < i2) {
                strGroup = strReplaceAll;
                i2 = iAbs2;
            }
        }
        Matcher matcher2 = GROUPED_PAIRS.matcher(str);
        while (matcher2.find()) {
            String strReplaceAll2 = matcher2.group().replaceAll("[^0-9]", "");
            if (strReplaceAll2.length() >= 4 && strReplaceAll2.length() <= 8 && (iAbs = Math.abs(matcher2.start() - i)) < i2) {
                strGroup = strReplaceAll2;
                i2 = iAbs;
            }
        }
        Matcher matcher3 = PLAIN.matcher(str);
        while (matcher3.find()) {
            int iAbs3 = Math.abs(matcher3.start() - i);
            if (iAbs3 < i2) {
                strGroup = matcher3.group();
                i2 = iAbs3;
            }
        }
        return strGroup;
    }

    private static void copyToClipboard(Context context, String str) {
        try {
            ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService("clipboard");
            if (clipboardManager != null) {
                clipboardManager.setPrimaryClip(ClipData.newPlainText("One-time code", str));
            }
        } catch (Throwable th) {
        }
    }

    private static boolean clipboardHasCode(Context context, String str) {
        ClipData primaryClip;
        CharSequence charSequenceCoerceToText;
        try {
            ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService("clipboard");
            return (clipboardManager == null || !clipboardManager.hasPrimaryClip() || (primaryClip = clipboardManager.getPrimaryClip()) == null || primaryClip.getItemCount() == 0 || (charSequenceCoerceToText = primaryClip.getItemAt(0).coerceToText(context)) == null || !str.equals(charSequenceCoerceToText.toString().trim())) ? false : true;
        } catch (Throwable th) {
            return false;
        }
    }

    private static String peek(Context context) {
        if (!enabled(context)) {
            return null;
        }
        synchronized (OneTimeCodes.class) {
            if (pendingCode == null) {
                return null;
            }
            if (System.currentTimeMillis() > pendingExpiresAt) {
                pendingCode = null;
                return null;
            }
            return pendingCode;
        }
    }

    private static void clear() {
        synchronized (OneTimeCodes.class) {
            pendingCode = null;
            pendingExpiresAt = 0L;
        }
    }

    public static boolean tryPaste(Context context, AccessibilityNodeInfo accessibilityNodeInfo) {
        String strPeek;
        boolean z;
        if (context == null || accessibilityNodeInfo == null || (strPeek = peek(context)) == null) {
            return false;
        }
        try {
            if (!accessibilityNodeInfo.isEditable()) {
                return false;
            }
            CharSequence text = accessibilityNodeInfo.getText();
            if (text != null && text.toString().contains(strPeek)) {
                clear();
                return true;
            }
            if (text != null && text.length() != 0) {
                z = false;
            } else {
                z = true;
            }
            if (!z && clipboardHasCode(context, strPeek) && accessibilityNodeInfo.performAction(32768)) {
                clear();
                return true;
            }
            if (z) {
                Bundle bundle = new Bundle();
                bundle.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", strPeek);
                if (accessibilityNodeInfo.performAction(2097152, bundle)) {
                    clear();
                    return true;
                }
            }
            return false;
        } catch (Throwable th) {
            return false; // M2: jadx dropped return on catch road
        }
    }
}
