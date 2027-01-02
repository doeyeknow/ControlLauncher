/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import java.util.HashMap;
import java.util.Map;

final class WindowIcons {
    private static final Map<String, Bitmap> BITMAPS;
    private static final Object[][] TABLE = {new Object[]{"MainActivity", "Control Home", 0}, new Object[]{"FinderMessagesActivity", "Messages", 18}, new Object[]{"MessagesActivity", "Messages", 18}, new Object[]{"ChatActivity", "Chat", 4}, new Object[]{"FileManagerActivity", "Files", 17}, new Object[]{"FileEditorActivity", "File editor", 21}, new Object[]{"SettingsActivity", "Settings", 6}, new Object[]{"DeepViewActivity", "Deep view", 5}, new Object[]{"BrowserActivity", "Browser", 1}, new Object[]{"ResourceEditorActivity", "Decompiler", 33}, new Object[]{"AppInspectorActivity", "App inspector", 25}, new Object[]{"ContactsActivity", "Contacts", 19}, new Object[]{"CallActivity", "Call", 20}, new Object[]{"WalkieActivity", "Walkie", 2}, new Object[]{"CameraActivity", "Camera", 15}, new Object[]{"WalletActivity", "Wallet", 14}, new Object[]{"TerminalActivity", "Terminal", 28}, new Object[]{"DatabaseViewerActivity", "Database", 31}, new Object[]{"ConnectionsActivity", "Connections", 7}, new Object[]{"ModulesActivity", "Modules", 30}, new Object[]{"SetupActivity", "Setup", 27}, new Object[]{"ControlRoomActivity", "Control room", 32}, new Object[]{"DeepControlActivity", "Deep control", 10}, new Object[]{"SensorsActivity", "Sensors", 5}, new Object[]{"LiveSensorsActivity", "Live sensors", 5}, new Object[]{"ServicesActivity", "Services", 31}, new Object[]{"RadioSurveyActivity", "Radio survey", 32}, new Object[]{"BatteryDiagnosticsActivity", "Battery", 16}, new Object[]{"PermissionsActivity", "Permissions", 10}, new Object[]{"DeviceOwnerPoliciesActivity", "Device admin", 11}, new Object[]{"SettingsAdminActivity", "Device admin", 11}, new Object[]{"DisplayLockActivity", "Display off", 11}, new Object[]{"LockActivity", "Locked", 11}, new Object[]{"BookmarksActivity", "Bookmarks", 1}, new Object[]{"DownloadActivity", "Downloads", 29}, new Object[]{"ShareAppActivity", "Share app", 23}, new Object[]{"TransferActivity", "Transfer", 29}, new Object[]{"TorrentActivity", "Torrents", 29}, new Object[]{"SkyGuideActivity", "Sky guide", 8}, new Object[]{"BackgroundActivity", "Backdrop", 8}, new Object[]{"HeldActivity", "Held notifications", 9}, new Object[]{"SmsLogActivity", "SMS log", 18}, new Object[]{"TextingNumberActivity", "Texting number", 18}, new Object[]{"VoiceProfileActivity", "Voice profile", 23}, new Object[]{"ChannelsActivity", "Channels", 2}, new Object[]{"RoomActivity", "Room", 2}, new Object[]{"ScanActivity", "Scan", 15}, new Object[]{"ImportActivity", "Import", 29}, new Object[]{"AppPickerActivity", "Pick app", 3}, new Object[]{"AppActivitiesActivity", "App activities", 3}, new Object[]{"AmActivity", "Activity manager", 33}, new Object[]{"WmActivity", "Window manager", 31}, new Object[]{"BinToolsActivity", "Tools", 28}, new Object[]{"BinaryRunActivity", "Run binary", 28}, new Object[]{"DeepSearchSetupActivity", "Deep search", 25}, new Object[]{"UsbAdbSetupActivity", "USB setup", 27}, new Object[]{"PsiphonShareActivity", "Psiphon share", 7}, new Object[]{"FileHotspotShareActivity", "Hotspot share", 7}, new Object[]{"PowerEfficiencyActivity", "Power saver", 16}, new Object[]{"HardwarePowerActivity", "Hardware power", 16}, new Object[]{"ContactEditActivity", "Edit contact", 19}, new Object[]{"ChannelEditActivity", "Edit channel", 2}, new Object[]{"AudioKeyListenActivity", "Audio key", 27}, new Object[]{"AudioKeyPlayActivity", "Audio key", 27}, new Object[]{"SettingsAboutActivity", "About", 13}, new Object[]{"SettingsFilterActivity", "Filter", 25}, new Object[]{"SettingsProfileActivity", "Profile", 23}, new Object[]{"SettingsRomActivity", "ROM", 31}, new Object[]{"SettingsSmsActivity", "SMS settings", 18}, new Object[]{"DeepViewSettingsActivity", "Deep view settings", 6}, new Object[]{"FingerprintEnrollActivity", "Fingerprint", 27}, new Object[]{"RingCommandActivity", "Ring command", 33}};
    private static final Map<String, Integer> INDEX = new HashMap();

    private WindowIcons() {
    }

    // 3.347 OOM repair: trim eviction + entry cap.
    static int cacheSize356() {
        synchronized (BITMAPS) { return BITMAPS.size(); }
    }
    static void clearCache347() {
        synchronized (BITMAPS) {
            BITMAPS.clear();
        }
    }

    static {
        for (int i = 0; i < TABLE.length; i++) {
            INDEX.put((String) TABLE[i][0], Integer.valueOf(i));
        }
        BITMAPS = new HashMap();
    }

    private static final class Identity {
        final int glyph;
        final String label;
        final int spectrumIndex;

        Identity(String str, int i, int i2) {
            this.label = str;
            this.glyph = i;
            this.spectrumIndex = i2;
        }
    }

    private static Identity identityFor(String str) {
        String strSubstring;
        if (str == null) {
            strSubstring = "";
        } else {
            strSubstring = str.substring(str.lastIndexOf(46) + 1);
        }
        Integer num = INDEX.get(strSubstring);
        if (num != null) {
            return new Identity((String) TABLE[num.intValue()][1], ((Integer) TABLE[num.intValue()][2]).intValue(), num.intValue());
        }
        String strReplaceAll = strSubstring.replaceAll("Activity$", "").replaceAll("([a-z])([A-Z])", "$1 $2");
        int iAbs = Math.abs(strSubstring.hashCode());
        int i = iAbs % 34;
        if (i == 26) {
            i = 13;
        }
        if (strReplaceAll.isEmpty()) {
            strReplaceAll = "Control";
        }
        return new Identity(strReplaceAll, i, TABLE.length + (iAbs % 24));
    }

    static String labelFor(String str) {
        String strLabelForClass289 = Surfaces289.labelForClass289(str);
        return strLabelForClass289 != null ? strLabelForClass289 : identityFor(str).label;
    }

    static Drawable drawableFor(Context context, String str) {
        Bitmap bitmapIconBitmap;
        Drawable drawableIconForClass289 = Surfaces289.iconForClass289(context, str);
        if (drawableIconForClass289 != null) {
            return drawableIconForClass289;
        }
        Identity identityIdentityFor = identityFor(str);
        synchronized (BITMAPS) {
            bitmapIconBitmap = BITMAPS.get(str);
            if (bitmapIconBitmap == null) {
                bitmapIconBitmap = iconBitmap(identityIdentityFor.glyph, identityIdentityFor.spectrumIndex);
                if (BITMAPS.size() > 64) BITMAPS.clear();
                BITMAPS.put(str, bitmapIconBitmap);
            }
        }
        return new BitmapDrawable(context.getResources(), bitmapIconBitmap);
    }

    static void apply(Activity activity) {
        Bitmap bitmapIconBitmap;
        if (Surfaces289.applyTaskDescription289(activity)) {
            return;
        }
        try {
            Identity identityIdentityFor = identityFor(activity.getClass().getName());
            synchronized (BITMAPS) {
                bitmapIconBitmap = BITMAPS.get(activity.getClass().getName());
                if (bitmapIconBitmap == null) {
                    bitmapIconBitmap = iconBitmap(identityIdentityFor.glyph, identityIdentityFor.spectrumIndex);
                    if (BITMAPS.size() > 64) BITMAPS.clear();
                    BITMAPS.put(activity.getClass().getName(), bitmapIconBitmap);
                }
            }
            activity.setTaskDescription(new ActivityManager.TaskDescription(identityIdentityFor.label, bitmapIconBitmap, -16777216));
        } catch (Throwable th) {
        }
    }

    private static Bitmap iconBitmap(int i, int i2) {
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmapCreateBitmap);
        Paint paint = new Paint(1);
        float f = 192;
        float f2 = f / 2.0f;
        float f3 = f * 0.47f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(-16777216);
        canvas.drawCircle(f2, f2, f3, paint);
        paint.setColor(IconPacks.spectrumColor(i2, Math.max(TABLE.length, 24)));
        canvas.drawCircle(f2, f2, 0.92f * f3, paint);
        Paint paint2 = new Paint(1);
        paint2.setStyle(Paint.Style.STROKE);
        paint2.setStrokeCap(Paint.Cap.ROUND);
        paint2.setStrokeJoin(Paint.Join.ROUND);
        paint2.setStrokeWidth(0.055f * f);
        paint2.setColor(1711276032);
        float f4 = f * 0.58f;
        PageGlyphs.drawRaw(canvas, i, f2, f2 + (0.012f * f), f4, paint2);
        paint2.setColor(-1);
        PageGlyphs.drawRaw(canvas, i, f2, f2, f4, paint2);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(f * 0.018f);
        paint.setColor(-1996488705);
        canvas.drawCircle(f2, f2, f3 * 0.8f, paint);
        return bitmapCreateBitmap;
    }

    static RectF discRect(float f) {
        float f2 = 0.03f * f;
        float f3 = f - f2;
        return new RectF(f2, f2, f3, f3);
    }
}
