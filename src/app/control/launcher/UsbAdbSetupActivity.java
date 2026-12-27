/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.apache.commons.compress.archivers.tar.TarConstants;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;

public class UsbAdbSetupActivity extends ThemedActivity {
    private static final String ACTION_USB_PERMISSION = "app.control.launcher.USB_ADB_PERMISSION";
    private static final String ADMIN = "app.control.launcher/app.control.launcher.AdminReceiver";
    private static final String[] PERMISSIONS = {"POST_NOTIFICATIONS", "READ_CONTACTS", "WRITE_CONTACTS", "CALL_PHONE", "READ_PHONE_STATE", "READ_CALL_LOG", "ANSWER_PHONE_CALLS", "SEND_SMS", "READ_SMS", "RECEIVE_SMS", "CAMERA", "RECORD_AUDIO", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "BLUETOOTH_CONNECT", "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO"};
    private static final String PKG = "app.control.launcher";
    private static final String REMOTE_APK = "/data/local/tmp/control-launcher.apk";
    private TextView logView;
    private CheckBox optAssistant;
    private CheckBox optDeviceOwner;
    private CheckBox optHome;
    private CheckBox optPermissions;
    private CheckBox optSms;
    private CheckBox optWireless;
    private Button runButton;
    private volatile boolean running;
    private ScrollView scroll;
    private BroadcastReceiver usbReceiver;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.addView(Ui.section(this, "Set up another device (USB-C cable)"));
        linearLayoutColumn.addView(Ui.body(this, "Connect the other phone with a USB-C to USB-C data cable (charge-only cables won't work). On the other phone: enable Developer options and USB debugging, unlock it, and approve \"Allow USB debugging?\" when it appears. This phone must support USB host (OTG) — most USB-C phones do. If nothing is detected, flip the cable ends or check the other phone's USB mode is not \"charging only\" with debugging off."));
        linearLayoutColumn.addView(Ui.body(this, "Control installs its own running version onto the other phone, then applies the options below. Device owner only works on a fresh phone with no accounts added; otherwise Android refuses and the exact error is logged. Wireless debugging still needs pairing on the other phone — the flag alone does not pair it."), Ui.wrap(0, 8, 0, 0, this));
        this.optPermissions = option(linearLayoutColumn, "Grant runtime permissions", true);
        this.optHome = option(linearLayoutColumn, "Make Control the home app", true);
        this.optSms = option(linearLayoutColumn, "Make Control the SMS app", false);
        this.optAssistant = option(linearLayoutColumn, "Make Control the assistant (Home-hold)", false);
        this.optWireless = option(linearLayoutColumn, "Enable wireless debugging flag", true);
        this.optDeviceOwner = option(linearLayoutColumn, "Set device owner (fresh phone, no accounts)", false);
        this.runButton = Ui.button(this, "Connect and set up", true);
        this.runButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.UsbAdbSetupActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                UsbAdbSetupActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(this.runButton, Ui.wrap(0, 14, 0, 0, this));
        this.logView = Ui.body(this, "");
        this.logView.setTextIsSelectable(true);
        this.logView.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(this.logView, Ui.wrap(0, 14, 0, 24, this));
        this.scroll = new ScrollView(this);
        this.scroll.addView(linearLayoutColumn);
        setContentView(this.scroll);
        Ui.applyWindowChrome(this);
        this.usbReceiver = new BroadcastReceiver() { // from class: app.control.launcher.UsbAdbSetupActivity.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String str;
                if (UsbAdbSetupActivity.ACTION_USB_PERMISSION.equals(intent.getAction())) {
                    boolean booleanExtra = intent.getBooleanExtra("permission", false);
                    UsbAdbSetupActivity usbAdbSetupActivity = UsbAdbSetupActivity.this;
                    if (booleanExtra) {
                        str = "USB permission granted.";
                    } else {
                        str = "USB permission denied — tap Connect and allow access to the device.";
                    }
                    usbAdbSetupActivity.log(str);
                    if (!booleanExtra || UsbAdbSetupActivity.this.running) {
                        return;
                    }
                    UsbAdbSetupActivity.this.startSetup();
                    return;
                }
                if ("android.hardware.usb.action.USB_DEVICE_ATTACHED".equals(intent.getAction())) {
                    UsbAdbSetupActivity.this.log("USB device attached.");
                } else if ("android.hardware.usb.action.USB_DEVICE_DETACHED".equals(intent.getAction())) {
                    UsbAdbSetupActivity.this.log("USB device detached.");
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(ACTION_USB_PERMISSION);
        intentFilter.addAction("android.hardware.usb.action.USB_DEVICE_ATTACHED");
        intentFilter.addAction("android.hardware.usb.action.USB_DEVICE_DETACHED");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(this.usbReceiver, intentFilter, 4);
        } else {
            registerReceiver(this.usbReceiver, intentFilter);
        }
        log("Ready. Plug in the other phone, then tap Connect.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        startSetup();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        try {
            unregisterReceiver(this.usbReceiver);
        } catch (Exception e) {
        }
        super.onDestroy();
    }

    private CheckBox option(LinearLayout linearLayout, String str, boolean z) {
        CheckBox checkBox = new CheckBox(this);
        checkBox.setText(str);
        checkBox.setChecked(z);
        checkBox.setTextColor(Ui.TEXT);
        linearLayout.addView(checkBox, Ui.wrap(0, 6, 0, 0, this));
        return checkBox;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(final String str) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.UsbAdbSetupActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                UsbAdbSetupActivity.this.lambda$log$2(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$log$2(String str) {
        this.logView.append(str + StringUtils.LF);
        this.scroll.post(new Runnable() { // from class: app.control.launcher.UsbAdbSetupActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                UsbAdbSetupActivity.this.lambda$log$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$log$1() {
        this.scroll.fullScroll(130);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Target {
        UsbDevice device;
        UsbInterface iface;
        UsbEndpoint in;
        UsbEndpoint out;

        private Target() {
        }
    }

    private Target findTarget(UsbManager usbManager) {
        Iterator<UsbDevice> it = usbManager.getDeviceList().values().iterator();
        while (true) {
            if (!it.hasNext()) {
                return null;
            }
            UsbDevice next = it.next();
            for (int i = 0; i < next.getInterfaceCount(); i++) {
                UsbInterface usbInterface = next.getInterface(i);
                if (usbInterface.getInterfaceClass() == 255 && usbInterface.getInterfaceSubclass() == 66 && usbInterface.getInterfaceProtocol() == 1) {
                    Target target = new Target();
                    target.device = next;
                    target.iface = usbInterface;
                    for (int i2 = 0; i2 < usbInterface.getEndpointCount(); i2++) {
                        UsbEndpoint endpoint = usbInterface.getEndpoint(i2);
                        if (endpoint.getType() == 2) {
                            if (endpoint.getDirection() == 128) {
                                target.in = endpoint;
                            } else {
                                target.out = endpoint;
                            }
                        }
                    }
                    if (target.in != null && target.out != null) {
                        return target;
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startSetup() {
        if (this.running) {
            return;
        }
        final UsbManager usbManager = (UsbManager) getSystemService("usb");
        if (usbManager == null) {
            log("No USB service on this phone.");
            return;
        }
        final Target targetFindTarget = findTarget(usbManager);
        if (targetFindTarget == null) {
            log("No ADB device found. Check: data cable, other phone unlocked, USB debugging on. USB devices seen: " + usbManager.getDeviceList().size() + ".");
            return;
        }
        if (!usbManager.hasPermission(targetFindTarget.device)) {
            log("Requesting USB permission for " + describe(targetFindTarget.device) + "…");
            usbManager.requestPermission(targetFindTarget.device, PendingIntent.getBroadcast(this, 0, new Intent(ACTION_USB_PERMISSION).setPackage(getPackageName()), (Build.VERSION.SDK_INT >= 31 ? 33554432 : 0) | 134217728));
            return;
        }
        this.running = true;
        this.runButton.setEnabled(false);
        final boolean zIsChecked = this.optPermissions.isChecked();
        final boolean zIsChecked2 = this.optHome.isChecked();
        final boolean zIsChecked3 = this.optSms.isChecked();
        final boolean zIsChecked4 = this.optAssistant.isChecked();
        final boolean zIsChecked5 = this.optWireless.isChecked();
        final boolean zIsChecked6 = this.optDeviceOwner.isChecked();
        new Thread(new Runnable() { // from class: app.control.launcher.UsbAdbSetupActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                UsbAdbSetupActivity.this.lambda$startSetup$4(usbManager, targetFindTarget, zIsChecked, zIsChecked2, zIsChecked3, zIsChecked4, zIsChecked5, zIsChecked6);
            }
        }, "usb-adb-setup").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSetup$4(UsbManager usbManager, Target target, boolean z, boolean z2, boolean z3, boolean z4, boolean z5, boolean z6) {
        Runnable runnable;
        try {
            try {
                runSetup(usbManager, target, z, z2, z3, z4, z5, z6);
                this.running = false;
                runnable = new Runnable() { // from class: app.control.launcher.UsbAdbSetupActivity$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        UsbAdbSetupActivity.this.lambda$startSetup$3();
                    }
                };
            } catch (Exception e) {
                log("Setup failed: " + e.getMessage());
                this.running = false;
                runnable = new Runnable() { // from class: app.control.launcher.UsbAdbSetupActivity$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        UsbAdbSetupActivity.this.lambda$startSetup$3();
                    }
                };
            }
            runOnUiThread(runnable);
        } catch (Throwable th) {
            this.running = false;
            runOnUiThread(new Runnable() { // from class: app.control.launcher.UsbAdbSetupActivity$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    UsbAdbSetupActivity.this.lambda$startSetup$3();
                }
            });
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSetup$3() {
        this.runButton.setEnabled(true);
    }

    private static String describe(UsbDevice usbDevice) {
        String productName = usbDevice.getProductName();
        return (productName != null ? productName + StringUtils.SPACE : "") + String.format(Locale.US, "(%04x:%04x)", Integer.valueOf(usbDevice.getVendorId()), Integer.valueOf(usbDevice.getProductId()));
    }

    private void runSetup(UsbManager usbManager, Target target, boolean z, boolean z2, boolean z3, boolean z4, boolean z5, boolean z6) throws Exception {
        log("Opening " + describe(target.device) + "…");
        UsbDeviceConnection usbDeviceConnectionOpenDevice = usbManager.openDevice(target.device);
        if (usbDeviceConnectionOpenDevice == null) {
            throw new Exception("Android refused to open the USB device (permission or host support).");
        }
        try {
            if (!usbDeviceConnectionOpenDevice.claimInterface(target.iface, true)) {
                throw new Exception("Could not claim the ADB interface — another app may hold it.");
            }
            AdbUsb adbUsb = new AdbUsb(usbDeviceConnectionOpenDevice, target.in, target.out);
            adbUsb.connect(this);
            log("ADB connected: " + adbUsb.banner);
            log("Other phone: " + adbUsb.shell("getprop ro.product.manufacturer; getprop ro.product.model; getprop ro.build.version.release", 30000).trim().replace(StringUtils.LF, " / "));
            File file = new File(getApplicationInfo().sourceDir);
            log("Pushing Control APK (" + (file.length() / FileUtils.ONE_KB) + " KB)…");
            adbUsb.push(file, REMOTE_APK, new AdbUsb.Progress() { // from class: app.control.launcher.UsbAdbSetupActivity$$ExternalSyntheticLambda5
                @Override // app.control.launcher.UsbAdbSetupActivity.AdbUsb.Progress
                public final void onPercent(int i) {
                    UsbAdbSetupActivity.this.lambda$runSetup$5(i);
                }
            });
            log("Installing…");
            String strShell = adbUsb.shell("pm install -r -d /data/local/tmp/control-launcher.apk; echo EXIT:$?", 300000);
            log(strShell.trim());
            if (!strShell.contains("Success")) {
                throw new Exception("Install did not report Success; stopping before options.");
            }
            if (z) {
                log("Granting runtime permissions…");
                int i = 0;
                for (String str : PERMISSIONS) {
                    String strShell2 = adbUsb.shell("pm grant app.control.launcher android.permission." + str + "; echo EXIT:$?", 30000);
                    if (strShell2.contains("EXIT:0")) {
                        i++;
                    } else {
                        log("  grant " + str + ": " + strShell2.trim().replace(StringUtils.LF, StringUtils.SPACE));
                    }
                }
                log("Permissions granted: " + i + SharePayload.PAGE_PATH + PERMISSIONS.length + ".");
            }
            if (z2) {
                role(adbUsb, "android.app.role.HOME", "home app");
            }
            if (z3) {
                role(adbUsb, "android.app.role.SMS", "SMS app");
            }
            if (z4) {
                role(adbUsb, "android.app.role.ASSISTANT", "assistant");
            }
            if (z5) {
                log("Wireless debugging flag: " + adbUsb.shell("settings put global adb_wifi_enabled 1; settings get global adb_wifi_enabled", 30000).trim() + " (pairing still happens on the other phone under Developer options).");
            }
            if (z6) {
                log("Setting device owner (fresh phone only)…");
                String strShell3 = adbUsb.shell("dpm set-device-owner app.control.launcher/app.control.launcher.AdminReceiver; echo EXIT:$?", 60000);
                log(strShell3.trim());
                if (!strShell3.contains("Success")) {
                    log("Device owner not set — accounts are probably present. The QR provisioning path is the reliable way on a fresh phone.");
                }
            }
            log("Launch on other phone: " + adbUsb.shell("am start -n app.control.launcher/.MainActivity; echo EXIT:$?", 30000).trim().replace(StringUtils.LF, StringUtils.SPACE));
            log("Done. Finish setup on the other phone.");
            try {
                usbDeviceConnectionOpenDevice.releaseInterface(target.iface);
            } catch (Exception e) {
            }
            usbDeviceConnectionOpenDevice.close();
        } catch (Throwable th) {
            try {
                usbDeviceConnectionOpenDevice.releaseInterface(target.iface);
            } catch (Exception e2) {
            }
            usbDeviceConnectionOpenDevice.close();
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runSetup$5(int i) {
        log("  push " + i + "%");
    }

    private void role(AdbUsb adbUsb, String str, String str2) throws Exception {
        log("Role " + str2 + ": " + adbUsb.shell("cmd role add-role-holder " + str + " app.control.launcher; echo EXIT:$?", 30000).trim().replace(StringUtils.LF, StringUtils.SPACE) + " holders=" + adbUsb.shell("cmd role get-role-holders " + str, 30000).trim());
    }

    static final class AdbUsb {
        private static final int AUTH_PUBLICKEY = 3;
        private static final int AUTH_SIGNATURE = 2;
        private static final int AUTH_TOKEN = 1;
        private static final int A_AUTH = 1213486401;
        private static final int A_CLSE = 1163086915;
        private static final int A_CNXN = 1314410051;
        private static final int A_OKAY = 1497451343;
        private static final int A_OPEN = 1313165391;
        private static final int A_WRTE = 1163154007;
        private static final int MAX_DATA = 262144;
        private static final byte[] SHA1_DIGEST_INFO = {TarConstants.LF_NORMAL, 33, TarConstants.LF_NORMAL, 9, 6, 5, 43, 14, 3, 2, 26, 5, 0, 4, 16};
        private static final int VERSION = 16777217;
        private final UsbDeviceConnection conn;
        private final UsbEndpoint in;
        private int lastRemoteId;
        private final UsbEndpoint out;
        private volatile Exception readerError;
        private final LinkedBlockingQueue<Msg> queue = new LinkedBlockingQueue<>();
        private int nextLocalId = 1;
        String banner = "";

        interface Progress {
            void onPercent(int i);
        }

        private static final class Msg {
            int arg0;
            int arg1;
            int cmd;
            byte[] data;

            private Msg() {
                this.data = new byte[0];
            }
        }

        AdbUsb(UsbDeviceConnection usbDeviceConnection, UsbEndpoint usbEndpoint, UsbEndpoint usbEndpoint2) {
            this.conn = usbDeviceConnection;
            this.in = usbEndpoint;
            this.out = usbEndpoint2;
        }

        void connect(Context context) throws Exception {
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.UsbAdbSetupActivity$AdbUsb$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AdbUsb.this.readLoop();
                }
            }, "usb-adb-reader");
            thread.setDaemon(true);
            thread.start();
            send(A_CNXN, VERSION, 262144, "host::features=shell_v2,cmd\u0000".getBytes(StandardCharsets.UTF_8));
            KeyPair keyPair = AdbKeyStore.keyPair(context);
            long jCurrentTimeMillis = System.currentTimeMillis() + 180000;
            boolean z = false;
            while (System.currentTimeMillis() < jCurrentTimeMillis) {
                Msg next = next(180000);
                if (next.cmd == A_CNXN) {
                    this.banner = new String(next.data, StandardCharsets.UTF_8).replace("\u0000", "").trim();
                    return;
                }
                if (next.cmd == A_AUTH && next.arg0 == 1) {
                    if (!z) {
                        send(A_AUTH, 2, 0, sign(keyPair, next.data));
                        z = true;
                    } else {
                        send(A_AUTH, 3, 0, (AndroidPubkey.encode((RSAPublicKey) keyPair.getPublic()) + "\u0000").getBytes(StandardCharsets.UTF_8));
                    }
                } else {
                    throw new Exception("Unexpected ADB message " + Integer.toHexString(next.cmd) + " during connect.");
                }
            }
            throw new Exception("Timed out waiting for ADB authorization — approve \"Allow USB debugging?\" on the other phone.");
        }

        private static byte[] sign(KeyPair keyPair, byte[] bArr) throws Exception {
            byte[] bArr2 = new byte[SHA1_DIGEST_INFO.length + bArr.length];
            System.arraycopy(SHA1_DIGEST_INFO, 0, bArr2, 0, SHA1_DIGEST_INFO.length);
            System.arraycopy(bArr, 0, bArr2, SHA1_DIGEST_INFO.length, bArr.length);
            Signature signature = Signature.getInstance("NONEwithRSA");
            signature.initSign(keyPair.getPrivate());
            signature.update(bArr2);
            return signature.sign();
        }

        String shell(String str, int i) throws Exception {
            int iOpenStream = openStream("shell:" + str);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            long jCurrentTimeMillis = System.currentTimeMillis() + ((long) i);
            while (System.currentTimeMillis() < jCurrentTimeMillis) {
                Msg next = next((int) Math.max(1L, jCurrentTimeMillis - System.currentTimeMillis()));
                if (next.cmd == A_WRTE && next.arg1 == iOpenStream) {
                    byteArrayOutputStream.write(next.data);
                    send(A_OKAY, iOpenStream, next.arg0, null);
                } else if (next.cmd == A_CLSE && next.arg1 == iOpenStream) {
                    return byteArrayOutputStream.toString(StandardCharsets.UTF_8.name());
                }
            }
            throw new Exception("Shell command timed out: " + str);
        }

        void push(File file, String str, Progress progress) throws Exception {
            String str2;
            int iOpenStream = openStream("sync:");
            int i = this.lastRemoteId;
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            writeSync(byteArrayOutputStream, "SEND", (str + ",33188").getBytes(StandardCharsets.UTF_8));
            writeStream(iOpenStream, i, byteArrayOutputStream.toByteArray());
            long length = file.length();
            FileInputStream fileInputStream = new FileInputStream(file);
            try {
                byte[] bArr = new byte[65536];
                int i2 = -1;
                long j = 0;
                while (true) {
                    int i3 = fileInputStream.read(bArr);
                    if (i3 <= 0) {
                        break;
                    }
                    ByteArrayOutputStream byteArrayOutputStream2 = new ByteArrayOutputStream();
                    byteArrayOutputStream2.write("DATA".getBytes(StandardCharsets.UTF_8));
                    putU32(byteArrayOutputStream2, i3);
                    byteArrayOutputStream2.write(bArr, 0, i3);
                    writeStream(iOpenStream, i, byteArrayOutputStream2.toByteArray());
                    j += (long) i3;
                    int i4 = length == 0 ? 100 : (int) ((100 * j) / length);
                    if (i4 / 25 != i2 / 25) {
                        progress.onPercent(i4);
                        i2 = i4;
                    }
                }
                fileInputStream.close();
                ByteArrayOutputStream byteArrayOutputStream3 = new ByteArrayOutputStream();
                byteArrayOutputStream3.write("DONE".getBytes(StandardCharsets.UTF_8));
                putU32(byteArrayOutputStream3, (int) (System.currentTimeMillis() / 1000));
                writeStream(iOpenStream, i, byteArrayOutputStream3.toByteArray());
                ByteArrayOutputStream byteArrayOutputStream4 = new ByteArrayOutputStream();
                long jCurrentTimeMillis = System.currentTimeMillis() + 120000;
                while (System.currentTimeMillis() < jCurrentTimeMillis) {
                    Msg next = next(TranscriptScroll.CAP);
                    if (next.cmd == A_WRTE && next.arg1 == iOpenStream) {
                        byteArrayOutputStream4.write(next.data);
                        send(A_OKAY, iOpenStream, next.arg0, null);
                        byte[] byteArray = byteArrayOutputStream4.toByteArray();
                        if (byteArray.length >= 8) {
                            String str3 = new String(byteArray, 0, 4, StandardCharsets.UTF_8);
                            if (str3.equals("OKAY")) {
                                send(A_CLSE, iOpenStream, i, null);
                                return;
                            } else if (str3.equals("FAIL")) {
                                int u32 = getU32(byteArray, 4);
                                if (byteArray.length >= u32 + 8) {
                                    str2 = new String(byteArray, 8, u32, StandardCharsets.UTF_8);
                                } else {
                                    str2 = "unknown";
                                }
                                throw new Exception("Push refused: " + str2);
                            }
                        } else {
                            continue;
                        }
                    } else if (next.cmd == A_CLSE && next.arg1 == iOpenStream) {
                        throw new Exception("Sync stream closed during push.");
                    }
                }
                throw new Exception("Push timed out.");
            } catch (Throwable th) {
                try {
                    fileInputStream.close();
                    throw th;
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                    throw th;
                }
            }
        }

        private int openStream(String str) throws Exception {
            int i = this.nextLocalId;
            this.nextLocalId = i + 1;
            send(A_OPEN, i, 0, (str + "\u0000").getBytes(StandardCharsets.UTF_8));
            long jCurrentTimeMillis = System.currentTimeMillis() + 60000;
            while (System.currentTimeMillis() < jCurrentTimeMillis) {
                Msg next = next(60000);
                if (next.cmd == A_OKAY && next.arg1 == i) {
                    this.lastRemoteId = next.arg0;
                    return i;
                }
                if (next.cmd == A_CLSE && next.arg1 == i) {
                    throw new Exception("Other phone refused service: " + str);
                }
            }
            throw new Exception("Timed out opening " + str);
        }

        private void writeStream(int i, int i2, byte[] bArr) throws Exception {
            send(A_WRTE, i, i2, bArr);
            long jCurrentTimeMillis = System.currentTimeMillis() + 60000;
            while (System.currentTimeMillis() < jCurrentTimeMillis) {
                Msg next = next(60000);
                if (next.cmd == A_OKAY && next.arg1 == i) {
                    return;
                }
                if (next.cmd == A_CLSE && next.arg1 == i) {
                    throw new Exception("Stream closed while writing.");
                }
            }
            throw new Exception("Timed out writing to stream.");
        }

        private Msg next(int i) throws Exception {
            Msg msgPoll = this.queue.poll(i, TimeUnit.MILLISECONDS);
            if (msgPoll == null) {
                if (this.readerError != null) {
                    throw this.readerError;
                }
                throw new Exception("Timed out waiting for the other phone.");
            }
            if (msgPoll.arg1 == -1 && this.readerError != null) {
                throw this.readerError;
            }
            return msgPoll;
        }

        private synchronized void send(int i, int i2, int i3, byte[] bArr) throws Exception {
            int length = bArr == null ? 0 : bArr.length;
            byte[] bArr2 = new byte[24];
            putU32(bArr2, 0, i);
            putU32(bArr2, 4, i2);
            putU32(bArr2, 8, i3);
            putU32(bArr2, 12, length);
            long j = 0;
            if (bArr != null) {
                for (byte b : bArr) {
                    j += (long) (b & 255);
                }
            }
            putU32(bArr2, 16, (int) j);
            putU32(bArr2, 20, ~i);
            writeAll(bArr2);
            if (length > 0) {
                writeAll(bArr);
            }
        }

        private void writeAll(byte[] bArr) throws Exception {
            int i = 0;
            while (i < bArr.length) {
                int iBulkTransfer = this.conn.bulkTransfer(this.out, bArr, i, Math.min(16384, bArr.length - i), 30000);
                if (iBulkTransfer <= 0) {
                    throw new Exception("USB write failed (" + iBulkTransfer + ") — cable disconnected?");
                }
                i += iBulkTransfer;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void readLoop() {
            while (true) {
                try {
                    this.queue.put(readMsg(new ArrayDeque<>(), new byte[16384]));
                } catch (Exception e) {
                    this.readerError = e;
                    Msg msg = new Msg();
                    msg.cmd = A_CLSE;
                    msg.arg1 = -1;
                    this.queue.offer(msg);
                    return;
                }
            }
        }

        private Msg readMsg(ArrayDeque<Byte> arrayDeque, byte[] bArr) throws Exception {
            byte[] exact = readExact(arrayDeque, bArr, 24);
            Msg msg = new Msg();
            msg.cmd = getU32(exact, 0);
            msg.arg0 = getU32(exact, 4);
            msg.arg1 = getU32(exact, 8);
            int u32 = getU32(exact, 12);
            if (u32 < 0 || u32 > 4194304) {
                throw new Exception("Bad ADB payload length " + u32 + ".");
            }
            if (u32 > 0) {
                msg.data = readExact(arrayDeque, bArr, u32);
            }
            return msg;
        }

        private byte[] readExact(ArrayDeque<Byte> arrayDeque, byte[] bArr, int i) throws Exception {
            byte[] bArr2 = new byte[i];
            int i2 = 0;
            while (i2 < i) {
                if (arrayDeque.isEmpty()) {
                    int iBulkTransfer = this.conn.bulkTransfer(this.in, bArr, bArr.length, 0);
                    if (iBulkTransfer < 0) {
                        throw new Exception("USB read failed (" + iBulkTransfer + ") — cable disconnected?");
                    }
                    for (int i3 = 0; i3 < iBulkTransfer; i3++) {
                        arrayDeque.add(Byte.valueOf(bArr[i3]));
                    }
                } else {
                    bArr2[i2] = arrayDeque.poll().byteValue();
                    i2++;
                }
            }
            return bArr2;
        }

        private static void writeSync(ByteArrayOutputStream byteArrayOutputStream, String str, byte[] bArr) throws Exception {
            byteArrayOutputStream.write(str.getBytes(StandardCharsets.UTF_8));
            putU32(byteArrayOutputStream, bArr.length);
            byteArrayOutputStream.write(bArr);
        }

        private static void putU32(ByteArrayOutputStream byteArrayOutputStream, int i) {
            byteArrayOutputStream.write(i & 255);
            byteArrayOutputStream.write((i >> 8) & 255);
            byteArrayOutputStream.write((i >> 16) & 255);
            byteArrayOutputStream.write((i >> 24) & 255);
        }

        private static void putU32(byte[] bArr, int i, int i2) {
            bArr[i] = (byte) i2;
            bArr[i + 1] = (byte) (i2 >> 8);
            bArr[i + 2] = (byte) (i2 >> 16);
            bArr[i + 3] = (byte) (i2 >> 24);
        }

        private static int getU32(byte[] bArr, int i) {
            return ((bArr[i + 3] & 255) << 24) | (bArr[i] & 255) | ((bArr[i + 1] & 255) << 8) | ((bArr[i + 2] & 255) << 16);
        }
    }
}
