/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DnsVpnService extends VpnService {
    public static final String ACTION_START = "app.control.launcher.START_FILTER";
    public static final String ACTION_STOP = "app.control.launcher.STOP_FILTER";
    private static final int NOTIF_ID = 1;
    private static final String TAG = "DnsVpnService";
    private static final String TUN_ADDR = "10.0.0.2";
    private static final byte[] VIRTUAL_DNS = {10, 0, 0, 1};
    private static final String VIRTUAL_DNS_STR = "10.0.0.1";
    private Thread readerThread;
    private volatile boolean running;
    private ParcelFileDescriptor tun;
    private FileOutputStream tunOut;
    private ExecutorService workers;
    private final Object writeLock = new Object();
    private int ipId = 1;

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            shutdown();
            return 2;
        }
        if (this.running) {
            return 1;
        }
        startForeground(1, buildNotification());
        if (!establish()) {
            shutdown();
            return 2;
        }
        this.running = true;
        Prefs.get(this).edit().putBoolean(Prefs.KEY_FILTER_ON, true).apply();
        this.workers = Executors.newCachedThreadPool();
        this.readerThread = new Thread(new Runnable() { // from class: app.control.launcher.DnsVpnService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                DnsVpnService.this.readLoop();
            }
        }, "dns-reader");
        this.readerThread.start();
        Log.i(TAG, "filter running");
        OwnLog.log(this, "Ad filter", "Local DNS filter started");
        return 1;
    }

    private Notification buildNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
        if (notificationManager.getNotificationChannel("control-background") == null) {
            notificationManager.createNotificationChannel(new NotificationChannel("control-background", "Ad filter", 1));
        }
        return new Notification.Builder(this, "control-background").setContentTitle("Control ad filter is on").setContentText("Ad and tracker lookups are being blocked on this device.").setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setOngoing(true).build();
    }

    private boolean establish() {
        VpnService.Builder builder = new Builder();
        builder.setSession("Control ad filter");
        builder.addAddress(TUN_ADDR, 32);
        builder.addDnsServer(VIRTUAL_DNS_STR);
        builder.addRoute(VIRTUAL_DNS_STR, 32);
        builder.setMtu(NatEngine.MTU);
        for (String str : Prefs.getSet(this, Prefs.KEY_BYPASS_APPS)) {
            try {
                builder.addDisallowedApplication(str);
            } catch (Exception e) {
                Log.w(TAG, "bypass failed for " + str, e);
            }
        }
        try {
            builder.addDisallowedApplication(getPackageName());
        } catch (Exception e2) {
        }
        try {
            this.tun = builder.establish();
            if (this.tun == null) {
                Log.e(TAG, "establish() returned null");
                return false;
            }
            this.tunOut = new FileOutputStream(this.tun.getFileDescriptor());
            return true;
        } catch (IllegalStateException | SecurityException e3) {
            Log.e(TAG, "establish() threw", e3);
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readLoop() {
        FileInputStream fileInputStream = new FileInputStream(this.tun.getFileDescriptor());
        byte[] bArr = new byte[32767];
        while (this.running) {
            try {
                int i = fileInputStream.read(bArr);
                if (i > 0) {
                    byte[] bArr2 = new byte[i];
                    System.arraycopy(bArr, 0, bArr2, 0, i);
                    handlePacket(bArr2);
                }
            } catch (IOException e) {
                if (this.running) {
                    Log.w(TAG, "tun read failed", e);
                    return;
                }
                return;
            }
        }
    }

    private void handlePacket(byte[] bArr) {
        int i;
        int i2;
        int iMin;
        if (bArr.length < 20 || (bArr[0] >> 4) != 4 || bArr.length < (i2 = (i = (bArr[0] & 15) * 4) + 8) || (bArr[9] & 255) != 17 || bArr[16] != VIRTUAL_DNS[0] || bArr[17] != VIRTUAL_DNS[1] || bArr[18] != VIRTUAL_DNS[2] || bArr[19] != VIRTUAL_DNS[3]) {
            return;
        }
        final int iU16 = u16(bArr, i);
        if (u16(bArr, i + 2) == 53 && (iMin = Math.min(u16(bArr, i + 4) - 8, bArr.length - i2)) >= 12) {
            final byte[] bArr2 = new byte[iMin];
            System.arraycopy(bArr, i2, bArr2, 0, iMin);
            final byte[] bArr3 = {bArr[12], bArr[13], bArr[14], bArr[15]};
            String qName = parseQName(bArr2);
            if (qName != null && Blocklist.isBlocked(this, qName)) {
                writePacket(buildPacket(VIRTUAL_DNS, bArr3, 53, iU16, nxDomain(bArr2)));
                Prefs.get(this).edit().putLong(Prefs.KEY_BLOCKED_COUNT, Prefs.get(this).getLong(Prefs.KEY_BLOCKED_COUNT, 0L) + 1).apply();
            } else if (this.workers != null) {
                this.workers.execute(new Runnable() { // from class: app.control.launcher.DnsVpnService$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        DnsVpnService.this.lambda$handlePacket$0(bArr2, bArr3, iU16);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r1v0 */
    /* JADX WARN: Type inference failed for: r1v1 */
    /* JADX WARN: Type inference failed for: r1v13 */
    /* JADX WARN: Type inference failed for: r1v14 */
    /* JADX WARN: Type inference failed for: r1v15 */
    /* JADX WARN: Type inference failed for: r1v2, types: [java.net.DatagramSocket] */
    /* JADX WARN: Type inference failed for: r1v4 */
    /* JADX WARN: Type inference failed for: r1v5 */
    /* JADX INFO: renamed from: forward, reason: merged with bridge method [inline-methods] */
    public void lambda$handlePacket$0(byte[] bArr, byte[] bArr2, int i) {
        DatagramSocket datagramSocket;
        try {
            datagramSocket = new DatagramSocket();
        } catch (Exception e) {
            return;
        }
        try (DatagramSocket socket = datagramSocket) {
            if (!protect(socket)) {
                Log.w(TAG, "protect() refused");
                return;
            }
            socket.setSoTimeout(LiveRelay.CHUNK_SAMPLES);
            socket.send(new DatagramPacket(bArr, bArr.length, InetAddress.getByName(Prefs.upstreamDns(this)), 53));
            byte[] bArr3 = new byte[4096];
            DatagramPacket datagramPacket = new DatagramPacket(bArr3, 4096);
            socket.receive(datagramPacket);
            byte[] bArr4 = new byte[datagramPacket.getLength()];
            System.arraycopy(bArr3, 0, bArr4, 0, datagramPacket.getLength());
            writePacket(buildPacket(VIRTUAL_DNS, bArr2, 53, i, bArr4));
        } catch (Exception e) {
            Log.w(TAG, "forward failed: " + e.getMessage());
        }
    }

    private void writePacket(byte[] bArr) {
        if (bArr == null) {
            return;
        }
        synchronized (this.writeLock) {
            try {
                if (this.tunOut != null) {
                    this.tunOut.write(bArr);
                    this.tunOut.flush();
                }
            } catch (IOException e) {
                Log.w(TAG, "tun write failed", e);
            }
        }
    }

    private void shutdown() {
        if (this.running) {
            OwnLog.log(this, "Ad filter", "Local DNS filter stopped");
        }
        this.running = false;
        Prefs.get(this).edit().putBoolean(Prefs.KEY_FILTER_ON, false).apply();
        if (this.workers != null) {
            this.workers.shutdownNow();
        }
        try {
            if (this.tun != null) {
                this.tun.close();
            }
        } catch (IOException e) {
        }
        this.tun = null;
        this.tunOut = null;
        stopForeground(true);
        stopSelf();
    }

    @Override // android.net.VpnService
    public void onRevoke() {
        shutdown();
        super.onRevoke();
    }

    @Override // android.app.Service
    public void onDestroy() {
        this.running = false;
        super.onDestroy();
    }

    static String parseQName(byte[] bArr) {
        int i;
        try {
            if (bArr.length < 13) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            int i2 = 12;
            while (true) {
                int i3 = 0;
                if (i2 >= bArr.length || (i = bArr[i2] & 255) == 0) {
                    break; // M2: jadx duplicated break removed
                }
                if (i > 63) {
                    return null;
                }
                i2++;
                while (i3 < i && i2 < bArr.length) {
                    sb.append((char) (bArr[i2] & 255));
                    i3++;
                    i2++;
                }
                sb.append('.');
            }
            if (sb.length() == 0) {
                return null;
            }
            return sb.substring(0, sb.length() - 1);
        } catch (Exception e) {
            return null;
        }
    }

    static byte[] nxDomain(byte[] bArr) {
        int i = 12;
        while (i < bArr.length && bArr[i] != 0) {
            i += (bArr[i] & 255) + 1;
        }
        int iMin = Math.min(bArr.length, i + 5);
        byte[] bArr2 = new byte[iMin];
        System.arraycopy(bArr, 0, bArr2, 0, iMin);
        bArr2[2] = (byte) ((bArr[2] & 1) | 128);
        bArr2[3] = -125;
        bArr2[6] = 0;
        bArr2[7] = 0;
        bArr2[8] = 0;
        bArr2[9] = 0;
        bArr2[10] = 0;
        bArr2[11] = 0;
        return bArr2;
    }

    private byte[] buildPacket(byte[] bArr, byte[] bArr2, int i, int i2, byte[] bArr3) {
        int length = bArr3.length + 8;
        int i3 = length + 20;
        byte[] bArr4 = new byte[i3];
        bArr4[0] = 69;
        bArr4[1] = 0;
        put16(bArr4, 2, i3);
        int i4 = (this.ipId + 1) & 65535;
        this.ipId = i4;
        put16(bArr4, 4, i4);
        put16(bArr4, 6, 0);
        bArr4[8] = 64;
        bArr4[9] = 17;
        System.arraycopy(bArr, 0, bArr4, 12, 4);
        System.arraycopy(bArr2, 0, bArr4, 16, 4);
        put16(bArr4, 10, checksum(bArr4, 0, 20));
        put16(bArr4, 20, i);
        put16(bArr4, 22, i2);
        put16(bArr4, 24, length);
        put16(bArr4, 26, 0);
        System.arraycopy(bArr3, 0, bArr4, 28, bArr3.length);
        put16(bArr4, 26, udpChecksum(bArr4, bArr, bArr2, bArr3));
        return bArr4;
    }

    private static int udpChecksum(byte[] bArr, byte[] bArr2, byte[] bArr3, byte[] bArr4) {
        int length = bArr4.length + 8;
        long jU16 = ((long) (u16(bArr2, 0) + u16(bArr2, 2) + u16(bArr3, 0) + u16(bArr3, 2))) + 0 + ((long) (length + 17));
        int i = 20;
        while (true) {
            int i2 = length + 20;
            if (i >= i2) {
                break;
            }
            int i3 = i + 1;
            jU16 += (long) ((i3 < i2 ? bArr[i3] & 255 : 0) | ((bArr[i] & 255) << 8));
            i += 2;
        }
        while (true) {
            long j = jU16 >> 16;
            if (j == 0) {
                break;
            }
            jU16 = (jU16 & 65535) + j;
        }
        int i4 = (int) ((~jU16) & 65535);
        if (i4 == 0) {
            return 65535;
        }
        return i4;
    }

    private static int checksum(byte[] bArr, int i, int i2) {
        int i3 = i;
        long j = 0;
        while (true) {
            int i4 = i + i2;
            if (i3 >= i4) {
                break;
            }
            int i5 = i3 + 1;
            j += (long) ((i5 < i4 ? bArr[i5] & 255 : 0) | ((bArr[i3] & 255) << 8));
            i3 += 2;
        }
        while (true) {
            long j2 = j >> 16;
            if (j2 == 0) {
                return (int) ((~j) & 65535);
            }
            j = (j & 65535) + j2;
        }
    }

    static int u16(byte[] bArr, int i) {
        return (bArr[i + 1] & 255) | ((bArr[i] & 255) << 8);
    }

    private static void put16(byte[] bArr, int i, int i2) {
        bArr[i] = (byte) (i2 >> 8);
        bArr[i + 1] = (byte) i2;
    }
}
