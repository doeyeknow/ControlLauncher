/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.net.wifi.WifiManager;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Locale;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import org.bouncycastle.asn1.eac.EACTags;
import org.bouncycastle.crypto.signers.mldsa.MLDSAEngine;
import org.bouncycastle.tls.TlsFatalAlert;
import org.bouncycastle.tls.TlsFatalAlertReceived;
import org.bouncycastle.tls.TlsNoCloseNotifyException;

public final class AdbClient {
    public static final String MARKER340 = "adb-verifyerror-fix-3.340";
    private static final int A_AUTH = 1213486401;
    private static final int A_CLSE = 1163086915;
    private static final int A_CNXN = 1314410051;
    private static final int A_OKAY = 1497451343;
    private static final int A_OPEN = 1313165391;
    private static final int A_VERSION = 16777217;
    private static final int A_WRTE = 1163154007;
    private static final int MAX_DATA = 1048576;

    public static final class Result {
        public boolean authorized;
        public boolean connected;
        public boolean droppedAfterTls;
        public InetAddress usedHost;
        public String output = "";
        public String error = "";
    }

    private AdbClient() {
    }

    public static Result runShell(Context context, InetAddress inetAddress, int i, String str, int i2) {
        try {
            return runShell(AdbKeyStore.keyPair(context), AdbKeyStore.certificate(context).getEncoded(), candidatesWithWifi(context, inetAddress), inetAddress, i, str, i2);
        } catch (Exception e) {
            Result result = new Result();
            result.error = "Control's ADB key could not be loaded: " + e.getClass().getSimpleName();
            return result;
        }
    }

    private static InetAddress[] candidatesWithWifi(Context context, InetAddress inetAddress) {
        int ipAddress;
        ArrayList arrayList = new ArrayList();
        for (InetAddress inetAddress2 : AdbEndpoints.candidates(inetAddress)) {
            arrayList.add(inetAddress2);
        }
        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            if (wifiManager != null && wifiManager.getConnectionInfo() != null && (ipAddress = wifiManager.getConnectionInfo().getIpAddress()) != 0) {
                InetAddress byAddress = InetAddress.getByAddress(new byte[]{(byte) ipAddress, (byte) (ipAddress >> 8), (byte) (ipAddress >> 16), (byte) (ipAddress >> 24)});
                if (!arrayList.contains(byAddress)) {
                    arrayList.add(byAddress);
                }
            }
        } catch (Exception e) {
        }
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterfaceNextElement = networkInterfaces.nextElement();
                if (networkInterfaceNextElement.isUp() && !networkInterfaceNextElement.isLoopback()) {
                    Enumeration<InetAddress> inetAddresses = networkInterfaceNextElement.getInetAddresses();
                    while (inetAddresses.hasMoreElements()) {
                        InetAddress inetAddressNextElement = inetAddresses.nextElement();
                        if ((inetAddressNextElement instanceof Inet4Address) && !inetAddressNextElement.isLoopbackAddress() && !arrayList.contains(inetAddressNextElement)) {
                            arrayList.add(inetAddressNextElement);
                        }
                    }
                }
            }
        } catch (Exception e2) {
        }
        return (InetAddress[]) arrayList.toArray(new InetAddress[0]);
    }

    public static Result runShell(KeyPair keyPair, byte[] bArr, InetAddress inetAddress, int i, String str, int i2) {
        return runShell(keyPair, bArr, AdbEndpoints.candidates(inetAddress), inetAddress, i, str, i2);
    }

    static Result runShell(KeyPair keyPair, byte[] bArr, InetAddress[] inetAddressArr, InetAddress inetAddress, int i, String str, int i2) {
        int length = inetAddressArr.length;
        Object obj = null;
        Result result = null;
        int i3 = 0;
        while (i3 < length) {
            InetAddress inetAddress2 = inetAddressArr[i3];
            Object[][] objArr = {new Object[]{"adb", Boolean.TRUE, Boolean.FALSE, "BC adb/features"}, new Object[]{obj, Boolean.TRUE, Boolean.FALSE, "BC no-ALPN/features"}, new Object[]{obj, Boolean.FALSE, Boolean.FALSE, "BC no-ALPN/legacy"}, new Object[]{"adb", Boolean.TRUE, Boolean.TRUE, "Conscrypt adb/features"}};
            int i4 = 0;
            while (i4 < 4) {
                Object[] objArr2 = objArr[i4];
                int i5 = i4;
                InetAddress inetAddress3 = inetAddress2;
                Result resultRunShellOnce = runShellOnce(keyPair, bArr, inetAddress2, i, str, AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS, i2, (String) objArr2[0], ((Boolean) objArr2[1]).booleanValue(), ((Boolean) objArr2[2]).booleanValue());
                resultRunShellOnce.usedHost = inetAddress3;
                if (!resultRunShellOnce.connected && resultRunShellOnce.error != null && !resultRunShellOnce.error.isEmpty()) {
                    resultRunShellOnce.error = "[" + String.valueOf(objArr2[3]) + "] " + resultRunShellOnce.error;
                }
                if (resultRunShellOnce.connected) {
                    return resultRunShellOnce;
                }
                i4 = i5 + 1;
                inetAddress2 = inetAddress3;
                result = resultRunShellOnce;
            }
            i3++;
            obj = null;
        }
        if (result != null) {
            return result;
        }
        Result result2 = new Result();
        result2.error = "No ADB address to try.";
        return result2;
    }

    /* JADX WARN: Code duplicated, block: B:103:0x01d0 A[Catch: Exception -> 0x0310, all -> 0x031e, TryCatch #14 {Exception -> 0x0310, blocks: (B:76:0x0166, B:77:0x0177, B:86:0x018b, B:87:0x019d, B:89:0x01a4, B:91:0x01ac, B:107:0x01f3, B:109:0x01f9, B:110:0x01fe, B:112:0x0209, B:94:0x01b9, B:104:0x01de, B:103:0x01d0, B:122:0x0236, B:125:0x0261, B:135:0x0286, B:136:0x02b5, B:152:0x02ea, B:154:0x02f6, B:156:0x02fe), top: B:227:0x0166 }] */
    /* JADX WARN: Code duplicated, block: B:109:0x01f9 A[Catch: Exception -> 0x0310, all -> 0x031e, TryCatch #14 {Exception -> 0x0310, blocks: (B:76:0x0166, B:77:0x0177, B:86:0x018b, B:87:0x019d, B:89:0x01a4, B:91:0x01ac, B:107:0x01f3, B:109:0x01f9, B:110:0x01fe, B:112:0x0209, B:94:0x01b9, B:104:0x01de, B:103:0x01d0, B:122:0x0236, B:125:0x0261, B:135:0x0286, B:136:0x02b5, B:152:0x02ea, B:154:0x02f6, B:156:0x02fe), top: B:227:0x0166 }] */
    /* JADX WARN: Code duplicated, block: B:114:0x0215  */
    /* JADX WARN: Code duplicated, block: B:120:0x0220  */
    /* JADX WARN: Code duplicated, block: B:121:0x022e  */
    /* JADX WARN: Code duplicated, block: B:123:0x0259  */
    /* JADX WARN: Code duplicated, block: B:127:0x0274  */
    /* JADX WARN: Code duplicated, block: B:133:0x027f  */
    /* JADX WARN: Code duplicated, block: B:135:0x0286 A[Catch: Exception -> 0x0310, all -> 0x031e, TRY_ENTER, TryCatch #14 {Exception -> 0x0310, blocks: (B:76:0x0166, B:77:0x0177, B:86:0x018b, B:87:0x019d, B:89:0x01a4, B:91:0x01ac, B:107:0x01f3, B:109:0x01f9, B:110:0x01fe, B:112:0x0209, B:94:0x01b9, B:104:0x01de, B:103:0x01d0, B:122:0x0236, B:125:0x0261, B:135:0x0286, B:136:0x02b5, B:152:0x02ea, B:154:0x02f6, B:156:0x02fe), top: B:227:0x0166 }] */
    /* JADX WARN: Code duplicated, block: B:138:0x02c1  */
    /* JADX WARN: Code duplicated, block: B:150:0x02e7  */
    /* JADX WARN: Code duplicated, block: B:151:0x02e9  */
    /* JADX WARN: Code duplicated, block: B:159:0x0305  */
    /* JADX WARN: Code duplicated, block: B:188:0x0349 A[Catch: all -> 0x03af, TryCatch #6 {all -> 0x03af, blocks: (B:186:0x0343, B:188:0x0349, B:190:0x0356, B:194:0x0360, B:195:0x0386, B:189:0x0352), top: B:218:0x0343 }] */
    /* JADX WARN: Code duplicated, block: B:189:0x0352 A[Catch: all -> 0x03af, TryCatch #6 {all -> 0x03af, blocks: (B:186:0x0343, B:188:0x0349, B:190:0x0356, B:194:0x0360, B:195:0x0386, B:189:0x0352), top: B:218:0x0343 }] */
    /* JADX WARN: Code duplicated, block: B:193:0x035e  */
    /* JADX WARN: Code duplicated, block: B:195:0x0386 A[Catch: all -> 0x03af, TRY_LEAVE, TryCatch #6 {all -> 0x03af, blocks: (B:186:0x0343, B:188:0x0349, B:190:0x0356, B:194:0x0360, B:195:0x0386, B:189:0x0352), top: B:218:0x0343 }] */
    /* JADX WARN: Code duplicated, block: B:198:0x03a4  */
    /* JADX WARN: Code duplicated, block: B:207:0x03b3  */
    /* JADX WARN: Code duplicated, block: B:213:0x03a9 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:216:0x00e8 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:219:0x021a A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:221:0x0149 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:225:0x009d A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:227:0x0166 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:228:0x030a A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:22:0x006a  */
    /* JADX WARN: Code duplicated, block: B:230:0x02c6 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:234:0x00d0 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:238:0x0279 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:240:0x03b8 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:242:0x0183 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:252:0x02b5 A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:254:0x0177 A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:255:0x0209 A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:256:0x0261 A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:266:? A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:26:0x0073  */
    /* JADX WARN: Code duplicated, block: B:30:0x0091 A[Catch: Exception -> 0x006d, all -> 0x031e, TRY_ENTER, TRY_LEAVE, TryCatch #2 {Exception -> 0x006d, blocks: (B:30:0x0091, B:40:0x00a7), top: B:215:0x008f }] */
    /* JADX WARN: Code duplicated, block: B:32:0x0098  */
    /* JADX WARN: Code duplicated, block: B:38:0x00a3 A[Catch: all -> 0x031e, Exception -> 0x0323, TRY_ENTER, TRY_LEAVE, TryCatch #11 {Exception -> 0x0323, blocks: (B:27:0x0075, B:38:0x00a3, B:49:0x00d7), top: B:223:0x0075 }] */
    /* JADX WARN: Code duplicated, block: B:40:0x00a7 A[Catch: Exception -> 0x006d, all -> 0x031e, TRY_ENTER, TRY_LEAVE, TryCatch #2 {Exception -> 0x006d, blocks: (B:30:0x0091, B:40:0x00a7), top: B:215:0x008f }] */
    /* JADX WARN: Code duplicated, block: B:42:0x00cb  */
    /* JADX WARN: Code duplicated, block: B:48:0x00d6  */
    /* JADX WARN: Code duplicated, block: B:55:0x00f1  */
    /* JADX WARN: Code duplicated, block: B:58:0x00fa  */
    /* JADX WARN: Code duplicated, block: B:61:0x0103  */
    /* JADX WARN: Code duplicated, block: B:63:0x0107  */
    /* JADX WARN: Code duplicated, block: B:75:0x0157  */
    /* JADX WARN: Code duplicated, block: B:79:0x017e  */
    /* JADX WARN: Code duplicated, block: B:85:0x0189 A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:86:0x018b A[Catch: Exception -> 0x0310, all -> 0x031e, TRY_ENTER, TryCatch #14 {Exception -> 0x0310, blocks: (B:76:0x0166, B:77:0x0177, B:86:0x018b, B:87:0x019d, B:89:0x01a4, B:91:0x01ac, B:107:0x01f3, B:109:0x01f9, B:110:0x01fe, B:112:0x0209, B:94:0x01b9, B:104:0x01de, B:103:0x01d0, B:122:0x0236, B:125:0x0261, B:135:0x0286, B:136:0x02b5, B:152:0x02ea, B:154:0x02f6, B:156:0x02fe), top: B:227:0x0166 }] */
    private static Result runShellOnce(KeyPair keyPair, byte[] bArr, InetAddress inetAddress, int i, String str, int i2, int i3, String str2, boolean z, boolean z2) {
        // 3.340 VerifyError repair (Tim crash
        // 3.339/3.338 at AdbStarter.tryShell):
        // register v9 held Throwable where the
        // verifier expected Exception. The
        // jadx-restored Exception local merged
        // with Throwable catch roads at shared
        // tails; widening to Throwable removes
        // every narrowing merge. Marker:
        // adb-verifyerror-fix-3.340
        Throwable e = null;
        AdbTls.Connection connection = null; // M2 init: catch roads
        SSLSocket sSLSocket = null;
        String str3 = "CNXN exchange"; // M2 init: matches str17 initial stage
        AdbTls.Connection connectionConnect;
        OutputStream outputStream;
        InputStream inputStream;
        Throwable th = null;
        String message;
        String str4;
        Message message2;
        String str5;
        String str6;
        boolean z3;
        boolean z4 = false; // M2 init: shell_v2 flag, set on CNXN road
        boolean z5;
        String str7;
        String str8;
        long jCurrentTimeMillis;
        StringBuilder sb;
        ByteArrayOutputStream byteArrayOutputStream;
        int i4;
        int i5;
        boolean z6;
        boolean z7;
        boolean z8;
        Message message3;
        InputStream inputStream2;
        String str9;
        boolean z9;
        String str10;
        boolean z10;
        String str11;
        String str12;
        boolean z11;
        String str13;
        byte[] byteArray;
        boolean z12;
        int i6;
        String str14;
        int le;
        int i7;
        String str15 = str;
        String str16 = "\u0000";
        Result result = new Result();
        String str17 = "CNXN exchange";
        String str18 = "TLS handshake";
        if (!z2) {
            try {
                connectionConnect = AdbTls.connect(keyPair, bArr, inetAddress, i, i2, 8000, str2);
                try {
                    InputStream inputStream3 = connectionConnect.inputStream();
                    outputStream = connectionConnect.outputStream();
                    inputStream = inputStream3;
                    sSLSocket = null;
                    if (z) {
                        str4 = "host::features=shell_v2,cmd,stat_v2,ls_v2,fixed_push_mkdir,abb,abb_exec,remount_shell,track_app,sendrecv_v2\u0000";
                    } else {
                        str4 = "host::\u0000";
                    }
                    send(outputStream, A_CNXN, A_VERSION, 1048576, str4.getBytes(StandardCharsets.UTF_8));
                    message2 = read(inputStream);
                    if (message2.command == A_AUTH) {
                        result.error = "The phone asked for classic ADB auth — Control's key is not paired with this phone.";
                        if (connectionConnect != null) {
                            connectionConnect.close();
                        }
                        if (sSLSocket != null) {
                            sSLSocket.close();
                        }
                        return result;
                    }
                    if (message2.command != A_CNXN) {
                        result.error = "Unexpected first message from the phone (" + name(message2.command) + ").";
                        if (connectionConnect != null) {
                            connectionConnect.close();
                        }
                        if (sSLSocket != null) {
                            sSLSocket.close();
                        }
                        return result;
                    }
                    result.connected = true;
                    str6 = new String(message2.payload, StandardCharsets.UTF_8);
                    z3 = false;
                    if (!z) {
                        z4 = false;
                    } else if (str6.contains("shell_v2")) {
                        z4 = true;
                    } else {
                        z4 = false;
                    }
                    z5 = !z4;
                    str7 = "shell:";
                    if (z4) {
                        str8 = "shell,v2,raw:";
                    } else {
                        str8 = "shell:";
                    }
                    send(outputStream, A_OPEN, 1, 0, (str8 + str15 + "\u0000").getBytes(StandardCharsets.UTF_8));
                    str5 = "shell open";
                    jCurrentTimeMillis = System.currentTimeMillis() + ((long) i3);
                    sb = new StringBuilder();
                    byteArrayOutputStream = new ByteArrayOutputStream();
                    i4 = -1;
                    i5 = 1;
                    while (System.currentTimeMillis() < jCurrentTimeMillis) {
                        message3 = read(inputStream);
                        inputStream2 = inputStream;
                        str3 = str17;
                        switch (message3.command) {
                            case A_CLSE /* 1163086915 */:
                                str12 = str16;
                                z11 = z5;
                                str13 = str7;
                                if (i4 >= 0) {
                                    send(outputStream, A_CLSE, i5, i4, null);
                                    result.authorized = true;
                                    result.output = sb.toString();
                                    if (connectionConnect != null) {
                                        connectionConnect.close();
                                    }
                                    if (sSLSocket != null) {
                                        sSLSocket.close();
                                        break;
                                    }
                                    return result;
                                }
                                if (!z11) {
                                    result.authorized = false;
                                    result.output = sb.toString();
                                    if (connectionConnect != null) {
                                        connectionConnect.close();
                                    }
                                    if (sSLSocket != null) {
                                        sSLSocket.close();
                                        break;
                                    }
                                    return result;
                                }
                                str10 = str13;
                                str9 = str;
                                str11 = str12;
                                send(outputStream, A_OPEN, 2, 0, (str10 + str9 + str11).getBytes(StandardCharsets.UTF_8));
                                z5 = true;
                                i5 = 2;
                                z9 = false;
                                z10 = false;
                                str7 = str10;
                                str16 = str11;
                                str17 = str3;
                                inputStream = inputStream2;
                                z4 = z9;
                                str15 = str9;
                                z3 = z10;
                                z5 = z5;
                                break;
                            case A_WRTE /* 1163154007 */:
                                if (z4) {
                                    byteArrayOutputStream.write(message3.payload, 0, message3.payload.length);
                                    byteArray = byteArrayOutputStream.toByteArray();
                                    z12 = false;
                                    i6 = 0;
                                    str14 = str16; // M2: loop-carry init, no-packet road
                                    while (byteArray.length - i6 >= 5 && (le = getLe(byteArray, i6 + 1)) >= 0 && (byteArray.length - i6) - 5 >= le) {
                                        str14 = str16;
                                        {
                                            i7 = byteArray[i6] & 255;
                                            String str19 = str7;
                                            if (i7 == 1 || i7 == 2) {
                                                sb.append(new String(byteArray, i6 + 5, le, StandardCharsets.UTF_8));
                                            } else if (i7 == 3) {
                                                z12 = true; // M3 parity: shell_v2 exit packet
                                            }
                                            i6 += le + 5;
                                            str7 = str19;
                                            str16 = str14;
                                            z5 = z5;
                                        }
                                    }
                                    byteArrayOutputStream.reset();
                                    if (i6 < byteArray.length) {
                                        byteArrayOutputStream.write(byteArray, i6, byteArray.length - i6);
                                    }
                                    send(outputStream, A_OKAY, i5, message3.arg0, null);
                                    if (z12) {
                                        result.authorized = true;
                                        result.output = sb.toString();
                                        if (connectionConnect != null) {
                                            connectionConnect.close();
                                        }
                                        if (sSLSocket != null) {
                                            sSLSocket.close();
                                            break;
                                        }
                                        return result;
                                    }
                                    str9 = str;
                                    str10 = str7;
                                    str11 = str14;
                                    z10 = false;
                                } else {
                                    String str20 = str16;
                                    z5 = z5;
                                    String str21 = str7;
                                    sb.append(new String(message3.payload, StandardCharsets.UTF_8));
                                    send(outputStream, A_OKAY, i5, message3.arg0, null);
                                    str9 = str;
                                    str10 = str21;
                                    str11 = str20;
                                    z10 = false;
                                }
                                z9 = z4;
                                str7 = str10;
                                str16 = str11;
                                str17 = str3;
                                inputStream = inputStream2;
                                z4 = z9;
                                str15 = str9;
                                z3 = z10;
                                z5 = z5;
                                break;
                            case A_AUTH /* 1213486401 */:
                                result.error = "The phone did not accept Control's key — it is not paired (or pairing was revoked).";
                                if (connectionConnect != null) {
                                    connectionConnect.close();
                                }
                                if (sSLSocket != null) {
                                    sSLSocket.close();
                                    break;
                                }
                                return result;
                            case A_OKAY /* 1497451343 */:
                                int i8 = message3.arg0;
                                str9 = str15;
                                i4 = i8;
                                z9 = z4;
                                z5 = z5;
                                str10 = str7;
                                z10 = false;
                                str11 = str16;
                                str7 = str10;
                                str16 = str11;
                                str17 = str3;
                                inputStream = inputStream2;
                                z4 = z9;
                                str15 = str9;
                                z3 = z10;
                                z5 = z5;
                                break;
                            default:
                                str9 = str15;
                                z5 = z5;
                                str10 = str7;
                                z10 = false;
                                str11 = str16;
                                z9 = z4;
                                str7 = str10;
                                str16 = str11;
                                str17 = str3;
                                inputStream = inputStream2;
                                z4 = z9;
                                str15 = str9;
                                z3 = z10;
                                z5 = z5;
                                break;
                        }
                    }
                    z6 = z3;
                    z7 = true;
                    if (i4 >= 0) {
                        z8 = z7;
                    } else {
                        z8 = z6;
                    }
                    result.authorized = z8;
                    result.output = sb.toString();
                    if (!result.authorized) {
                        result.error = "The phone never opened the shell service.";
                    }
                    if (connectionConnect != null) {
                        connectionConnect.close();
                    }
                    if (sSLSocket != null) {
                        sSLSocket.close();
                    }
                    return result;
                } catch (Exception eM1) { e = eM1;
                    e = e;
                    str3 = "CNXN exchange";
                    sSLSocket = null;
                    connection = connectionConnect;
                    if (e.getMessage() == null) {
                        message = e.getClass().getSimpleName();
                    } else {
                        message = e.getMessage();
                    }
                    if (result.connected) {
                        result.error = "Dropped at " + str18 + ": " + message;
                    } else {
                        result.droppedAfterTls = str3.equals(str18);
                        result.error = "Dropped at " + str18 + ": " + handshakeError(e);
                    }
                    if (connection != null) {
                        connection.close();
                    }
                    if (sSLSocket != null) {
                        sSLSocket.close();
                    }
                    return result;
                } catch (Throwable th2) {
                    th = th2;
                    sSLSocket = null;
                    connection = connectionConnect;
                    th = th;
                }
            } catch (Exception e2) {
                e = e2;
                str3 = "CNXN exchange";
                connection = null;
                sSLSocket = null;
            } catch (Throwable th3) {
                th = th3;
                connection = null;
                sSLSocket = null;
            }
            if (e.getMessage() == null) {
                message = e.getClass().getSimpleName();
            } else {
                message = e.getMessage();
            }
            if (result.connected) {
                result.droppedAfterTls = str3.equals(str18);
                result.error = "Dropped at " + str18 + ": " + handshakeError(e);
            } else {
                result.error = "Dropped at " + str18 + ": " + message;
            }
            if (connection != null) {
                connection.close();
            }
            if (sSLSocket != null) {
                try {
                    sSLSocket.close();
                } catch (Exception ignored) {
                }
            }
            return result;
        }
        try {
            SSLSocket sSLSocketConnectConscrypt = connectConscrypt(keyPair, bArr, inetAddress, i, i2, 8000, str2);
            try {
                InputStream inputStream4 = sSLSocketConnectConscrypt.getInputStream();
                outputStream = sSLSocketConnectConscrypt.getOutputStream();
                inputStream = inputStream4;
                sSLSocket = sSLSocketConnectConscrypt;
                connectionConnect = null;
                if (z) {
                    str4 = "host::features=shell_v2,cmd,stat_v2,ls_v2,fixed_push_mkdir,abb,abb_exec,remount_shell,track_app,sendrecv_v2\u0000";
                } else {
                    str4 = "host::\u0000";
                }
                try {
                    try {
                        send(outputStream, A_CNXN, A_VERSION, 1048576, str4.getBytes(StandardCharsets.UTF_8));
                        message2 = read(inputStream);
                        try {
                            if (message2.command == A_AUTH) {
                                result.error = "The phone asked for classic ADB auth — Control's key is not paired with this phone.";
                                if (connectionConnect != null) {
                                    connectionConnect.close();
                                }
                                if (sSLSocket != null) {
                                    try {
                                        sSLSocket.close();
                                    } catch (Exception e3) {
                                    }
                                }
                                return result;
                            }
                            if (message2.command != A_CNXN) {
                                result.error = "Unexpected first message from the phone (" + name(message2.command) + ").";
                                if (connectionConnect != null) {
                                    connectionConnect.close();
                                }
                                if (sSLSocket != null) {
                                    try {
                                        sSLSocket.close();
                                    } catch (Exception e4) {
                                    }
                                }
                                return result;
                            }
                            result.connected = true;
                            try {
                                str6 = new String(message2.payload, StandardCharsets.UTF_8);
                                z3 = false;
                                if (!z) {
                                    try {
                                        if (str6.contains("shell_v2")) {
                                            z4 = true;
                                        } else {
                                            z4 = false;
                                        }
                                    } catch (Exception e5) {
                                        e = e5;
                                        str3 = "CNXN exchange";
                                        connection = connectionConnect;
                                        str18 = "shell open";
                                    }
                                } else {
                                    z4 = false;
                                }
                                z5 = !z4;
                                str7 = "shell:";
                                if (z4) {
                                    str8 = "shell,v2,raw:";
                                } else {
                                    str8 = "shell:";
                                }
                                send(outputStream, A_OPEN, 1, 0, (str8 + str15 + "\u0000").getBytes(StandardCharsets.UTF_8));
                                str5 = "shell open";
                                jCurrentTimeMillis = System.currentTimeMillis() + ((long) i3);
                                try {
                                    sb = new StringBuilder();
                                    byteArrayOutputStream = new ByteArrayOutputStream();
                                    i4 = -1;
                                    i5 = 1;
                                    while (System.currentTimeMillis() < jCurrentTimeMillis) {
                                        try {
                                            message3 = read(inputStream);
                                            inputStream2 = inputStream;
                                            str3 = str17;
                                            switch (message3.command) {
                                                case A_CLSE /* 1163086915 */:
                                                    str12 = str16;
                                                    z11 = z5;
                                                    str13 = str7;
                                                    if (i4 >= 0) {
                                                        send(outputStream, A_CLSE, i5, i4, null);
                                                        result.authorized = true;
                                                        result.output = sb.toString();
                                                        if (connectionConnect != null) {
                                                            connectionConnect.close();
                                                        }
                                                        if (sSLSocket != null) {
                                                            try {
                                                                sSLSocket.close();
                                                                break;
                                                            } catch (Exception e6) {
                                                            }
                                                        }
                                                        return result;
                                                    }
                                                    if (!z11) {
                                                        result.authorized = false;
                                                        result.output = sb.toString();
                                                        if (connectionConnect != null) {
                                                            connectionConnect.close();
                                                        }
                                                        if (sSLSocket != null) {
                                                            try {
                                                                sSLSocket.close();
                                                                break;
                                                            } catch (Exception e7) {
                                                            }
                                                        }
                                                        return result;
                                                    }
                                                    str10 = str13;
                                                    str9 = str;
                                                    str11 = str12;
                                                    send(outputStream, A_OPEN, 2, 0, (str10 + str9 + str11).getBytes(StandardCharsets.UTF_8));
                                                    z5 = true;
                                                    i5 = 2;
                                                    z9 = false;
                                                    z10 = false;
                                                    str7 = str10;
                                                    str16 = str11;
                                                    str17 = str3;
                                                    inputStream = inputStream2;
                                                    z4 = z9;
                                                    str15 = str9;
                                                    z3 = z10;
                                                    z5 = z5;
                                                    break;
                                                case A_WRTE /* 1163154007 */:
                                                    if (z4) {
                                                        byteArrayOutputStream.write(message3.payload, 0, message3.payload.length);
                                                        byteArray = byteArrayOutputStream.toByteArray();
                                                        z12 = false;
                                                        i6 = 0;
                                                        str14 = str16; // M2: loop-carry init, no-packet road
                                                        while (byteArray.length - i6 >= 5 && (le = getLe(byteArray, i6 + 1)) >= 0 && (byteArray.length - i6) - 5 >= le) {
                                                            str14 = str16;
                                                            {
                                                                i7 = byteArray[i6] & 255;
                                                                String str110 = str7;
                                                                if (i7 == 1 || i7 == 2) { // M3 parity: stdout/stderr append, id3 exit
                                                                    sb.append(new String(byteArray, i6 + 5, le, StandardCharsets.UTF_8));
                                                                } else if (i7 == 3) {
                                                                    z12 = true;
                                                                }
                                                                i6 += le + 5;
                                                                str7 = str110;
                                                                str16 = str14;
                                                                z5 = z5;
                                                            }
                                                        }
                                                        byteArrayOutputStream.reset();
                                                        if (i6 < byteArray.length) {
                                                            byteArrayOutputStream.write(byteArray, i6, byteArray.length - i6);
                                                        }
                                                        send(outputStream, A_OKAY, i5, message3.arg0, null);
                                                        if (z12) {
                                                            result.authorized = true;
                                                            result.output = sb.toString();
                                                            if (connectionConnect != null) {
                                                                connectionConnect.close();
                                                            }
                                                            if (sSLSocket != null) {
                                                                try {
                                                                    sSLSocket.close();
                                                                    break;
                                                                } catch (Exception e8) {
                                                                }
                                                            }
                                                            return result;
                                                        }
                                                        str9 = str;
                                                        str10 = str7;
                                                        str11 = str14;
                                                        z10 = false;
                                                    } else {
                                                        String str22 = str16;
                                                        z5 = z5;
                                                        String str23 = str7;
                                                        sb.append(new String(message3.payload, StandardCharsets.UTF_8));
                                                        send(outputStream, A_OKAY, i5, message3.arg0, null);
                                                        str9 = str;
                                                        str10 = str23;
                                                        str11 = str22;
                                                        z10 = false;
                                                    }
                                                    z9 = z4;
                                                    str7 = str10;
                                                    str16 = str11;
                                                    str17 = str3;
                                                    inputStream = inputStream2;
                                                    z4 = z9;
                                                    str15 = str9;
                                                    z3 = z10;
                                                    z5 = z5;
                                                    break;
                                                case A_AUTH /* 1213486401 */:
                                                    result.error = "The phone did not accept Control's key — it is not paired (or pairing was revoked).";
                                                    if (connectionConnect != null) {
                                                        connectionConnect.close();
                                                    }
                                                    if (sSLSocket != null) {
                                                        try {
                                                            sSLSocket.close();
                                                            break;
                                                        } catch (Exception e9) {
                                                        }
                                                    }
                                                    return result;
                                                case A_OKAY /* 1497451343 */:
                                                    try {
                                                        int i9 = message3.arg0;
                                                        str9 = str15;
                                                        i4 = i9;
                                                        z9 = z4;
                                                        z5 = z5;
                                                        str10 = str7;
                                                        z10 = false;
                                                        str11 = str16;
                                                        str7 = str10;
                                                        str16 = str11;
                                                        str17 = str3;
                                                        inputStream = inputStream2;
                                                        z4 = z9;
                                                        str15 = str9;
                                                        z3 = z10;
                                                        z5 = z5;
                                                    } catch (Exception e10) {
                                                        e = e10;
                                                        str18 = str5;
                                                        connection = connectionConnect;
                                                        if (e.getMessage() == null) {
                                                            message = e.getClass().getSimpleName();
                                                        } else {
                                                            message = e.getMessage();
                                                        }
                                                        if (result.connected) {
                                                            result.droppedAfterTls = str3.equals(str18);
                                                            result.error = "Dropped at " + str18 + ": " + handshakeError(e);
                                                        } else {
                                                            result.error = "Dropped at " + str18 + ": " + message;
                                                        }
                                                        if (connection != null) {
                                                            connection.close();
                                                        }
                                                        if (sSLSocket != null) {
                                                            try {
                                                                sSLSocket.close();
                                                                break;
                                                            } catch (Exception e11) {
                                                            }
                                                        }
                                                        return result;
                                                    }
                                                    break;
                                                default:
                                                    str9 = str15;
                                                    z5 = z5;
                                                    str10 = str7;
                                                    z10 = false;
                                                    str11 = str16;
                                                    z9 = z4;
                                                    str7 = str10;
                                                    str16 = str11;
                                                    str17 = str3;
                                                    inputStream = inputStream2;
                                                    z4 = z9;
                                                    str15 = str9;
                                                    z3 = z10;
                                                    z5 = z5;
                                                    break;
                                            }
                                        } catch (EOFException e12) {
                                            z7 = true;
                                            z6 = false;
                                        }
                                    }
                                    z6 = z3;
                                    z7 = true;
                                    if (i4 >= 0) {
                                        z8 = z7;
                                    } else {
                                        z8 = z6;
                                    }
                                    result.authorized = z8;
                                    result.output = sb.toString();
                                    if (!result.authorized && result.error.isEmpty()) {
                                        result.error = "The phone never opened the shell service.";
                                    }
                                    if (connectionConnect != null) {
                                        connectionConnect.close();
                                    }
                                    if (sSLSocket != null) {
                                        try {
                                            sSLSocket.close();
                                        } catch (Exception e13) {
                                        }
                                    }
                                    return result;
                                } catch (Exception e14) {
                                    e = e14;
                                    str3 = str17;
                                }
                            } catch (Exception e15) {
                                e = e15;
                                str3 = "CNXN exchange";
                                str5 = "shell open";
                            }
                        } catch (Exception e16) {
                            e = e16;
                            str18 = "CNXN exchange";
                            str3 = str18;
                        }
                    } catch (Exception e17) {
                        e = e17;
                        str3 = "CNXN exchange";
                        connection = connectionConnect;
                        str18 = str3;
                    }
                } catch (Throwable th4) {
                    th = th4;
                    connection = connectionConnect;
                }
            } catch (Exception e18) {
                e = e18;
                str3 = "CNXN exchange";
                sSLSocket = sSLSocketConnectConscrypt;
                connection = null;
            } catch (Throwable th5) {
                th = th5;
                sSLSocket = sSLSocketConnectConscrypt;
                connection = null;
            }
        } catch (Exception e19) {
            e = e19;
            str3 = "CNXN exchange";
            connection = null;
            sSLSocket = null;
        } catch (Throwable th6) {
            th = th6;
            connection = null;
            sSLSocket = null;
        }
        try {
            if (e.getMessage() == null) {
                message = e.getClass().getSimpleName();
            } else {
                message = e.getMessage();
            }
            if (result.connected) {
                result.droppedAfterTls = str3.equals(str18);
                result.error = "Dropped at " + str18 + ": " + handshakeError(e);
            } else {
                result.error = "Dropped at " + str18 + ": " + message;
            }
            if (connection != null) {
                connection.close();
            }
            if (sSLSocket != null) {
                sSLSocket.close();
            }
            return result;
        } catch (Throwable th7) {
            th = th7;
            th = th;
            if (connection != null) {
                connection.close();
            }
            if (sSLSocket != null) {
                throw sneakyThrow(th);
            }
            try {
                sSLSocket.close();
                throw sneakyThrow(th);
            } catch (Exception e20) {
                throw sneakyThrow(th);
            }
        }
        // M2: jadx duplicated the finally tail here, unreachable after
        // the try-return / catch-rethrow above; removed.
    }

    // M2: jadx finally-rethrow artifact; th is Error/RuntimeException only
    // (checked Exceptions are caught separately as e in runShellOnce).
    private static RuntimeException sneakyThrow(Throwable th) {
        if (th instanceof RuntimeException) {
            return (RuntimeException) th;
        }
        if (th instanceof Error) {
            throw (Error) th;
        }
        throw new AssertionError(th);
    }

    private static SSLSocket connectConscrypt(KeyPair keyPair, byte[] bArr, InetAddress inetAddress, int i, int i2, int i3, String str) throws Exception {
        Certificate certificateGenerateCertificate = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(bArr));
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, null);
        keyStore.setKeyEntry("adb", keyPair.getPrivate(), new char[0], new Certificate[]{certificateGenerateCertificate});
        KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keyManagerFactory.init(keyStore, new char[0]);
        TrustManager[] trustManagerArr = {new X509TrustManager() { // from class: app.control.launcher.AdbClient.1
            @Override // javax.net.ssl.X509TrustManager
            public void checkClientTrusted(X509Certificate[] x509CertificateArr, String str2) {
            }

            @Override // javax.net.ssl.X509TrustManager
            public void checkServerTrusted(X509Certificate[] x509CertificateArr, String str2) {
            }

            @Override // javax.net.ssl.X509TrustManager
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        }};
        SSLContext sSLContext = SSLContext.getInstance("TLSv1.3");
        sSLContext.init(keyManagerFactory.getKeyManagers(), trustManagerArr, null);
        SSLSocket sSLSocket = (SSLSocket) sSLContext.getSocketFactory().createSocket();
        sSLSocket.connect(new InetSocketAddress(inetAddress, i), i2);
        sSLSocket.setSoTimeout(i3);
        if (str != null) {
            SSLParameters sSLParameters = sSLSocket.getSSLParameters();
            sSLParameters.setApplicationProtocols(new String[]{str});
            sSLSocket.setSSLParameters(sSLParameters);
        }
        sSLSocket.startHandshake();
        return sSLSocket;
    }

    private static String handshakeError(Throwable exc) {
        String strSubstring = exc.getClass().getName() + ": " + (exc.getMessage() == null ? "(no message)" : exc.getMessage());
        if (strSubstring.length() > 320) {
            strSubstring = strSubstring.substring(0, MLDSAEngine.DilithiumPolyT1PackedBytes);
        }
        if (exc instanceof TlsFatalAlertReceived) {
            if (isCertDesc(((TlsFatalAlertReceived) exc).getAlertDescription())) {
                return "The phone refused Control's key during the TLS handshake (" + strSubstring + "). Pair again from Deep view (Enter pairing code), and the bridge start will use the fresh pairing.";
            }
            return "The phone stopped the TLS handshake (" + strSubstring + ").";
        }
        if (exc instanceof TlsFatalAlert) {
            return "Control's TLS client stopped the handshake (" + strSubstring + ") — a TLS mismatch on Control's side, not the phone refusing the key.";
        }
        if (isCertAlert(exc)) {
            return "The phone closed the connection during the TLS handshake (" + strSubstring + "). If wireless debugging is on, the usual cause is that Control's key is not paired with this phone.";
        }
        return "Could not connect over TLS (" + strSubstring + "). If wireless debugging is on, the usual cause is that Control's key is not paired with this phone.";
    }

    private static boolean isCertDesc(int i) {
        switch (i) {
            case 40:
            case EACTags.CURRENCY_CODE /* 42 */:
            case EACTags.DATE_OF_BIRTH /* 43 */:
            case EACTags.CARDHOLDER_NATIONALITY /* 44 */:
            case EACTags.LANGUAGE_PREFERENCES /* 45 */:
            case 46:
            case 48:
            case 49:
            case EACTags.TRANSACTION_DATE /* 51 */:
            case 116:
                return true;
            default:
                return false;
        }
    }

    private static boolean isCertAlert(Throwable exc) {
        short alertDescription;
        if (exc instanceof ConnectException) {
            return false;
        }
        if ((exc instanceof EOFException) || (exc instanceof SocketException) || (exc instanceof TlsNoCloseNotifyException)) {
            return true;
        }
        if (!(exc instanceof TlsFatalAlertReceived)) {
            alertDescription = -1;
        } else {
            alertDescription = ((TlsFatalAlertReceived) exc).getAlertDescription();
        }
        if (alertDescription >= 0) {
            return isCertDesc(alertDescription);
        }
        String message = exc.getMessage();
        return message != null && message.toLowerCase(Locale.US).contains("certificate");
    }

    private static final class Message {
        int arg0;
        int arg1;
        int command;
        byte[] payload;

        private Message() {
            this.payload = new byte[0];
        }
    }

    private static void send(OutputStream outputStream, int i, int i2, int i3, byte[] bArr) throws Exception {
        if (bArr == null) {
            bArr = new byte[0];
        }
        int i4 = 0;
        for (byte b : bArr) {
            i4 += b & 255;
        }
        byte[] bArr2 = new byte[24];
        putLe(bArr2, 0, i);
        putLe(bArr2, 4, i2);
        putLe(bArr2, 8, i3);
        putLe(bArr2, 12, bArr.length);
        putLe(bArr2, 16, i4);
        putLe(bArr2, 20, ~i);
        outputStream.write(bArr2);
        if (bArr.length > 0) {
            outputStream.write(bArr);
        }
        outputStream.flush();
    }

    private static Message read(InputStream inputStream) throws Exception {
        byte[] bArr = new byte[24];
        readFully(inputStream, bArr, 0, 24);
        Message message = new Message();
        message.command = getLe(bArr, 0);
        message.arg0 = getLe(bArr, 4);
        message.arg1 = getLe(bArr, 8);
        int le = getLe(bArr, 12);
        if (le < 0 || le > 16777216) {
            throw new Exception("Implausible ADB payload length " + le);
        }
        message.payload = new byte[le];
        if (le > 0) {
            readFully(inputStream, message.payload, 0, le);
        }
        return message;
    }

    private static void readFully(InputStream inputStream, byte[] bArr, int i, int i2) throws Exception {
        int i3 = 0;
        while (i3 < i2) {
            int i4 = inputStream.read(bArr, i + i3, i2 - i3);
            if (i4 < 0) {
                throw new EOFException("ADB stream closed");
            }
            i3 += i4;
        }
    }

    private static void putLe(byte[] bArr, int i, int i2) {
        bArr[i] = (byte) i2;
        bArr[i + 1] = (byte) (i2 >> 8);
        bArr[i + 2] = (byte) (i2 >> 16);
        bArr[i + 3] = (byte) (i2 >> 24);
    }

    private static int getLe(byte[] bArr, int i) {
        return ((bArr[i + 3] & 255) << 24) | (bArr[i] & 255) | ((bArr[i + 1] & 255) << 8) | ((bArr[i + 2] & 255) << 16);
    }

    private static String name(int i) {
        switch (i) {
            case A_CLSE /* 1163086915 */:
                return "CLSE";
            case A_WRTE /* 1163154007 */:
                return "WRTE";
            case A_AUTH /* 1213486401 */:
                return "AUTH";
            case A_OPEN /* 1313165391 */:
                return "OPEN";
            case A_CNXN /* 1314410051 */:
                return "CNXN";
            case A_OKAY /* 1497451343 */:
                return "OKAY";
            default:
                return "0x" + Integer.toHexString(i);
        }
    }
}
