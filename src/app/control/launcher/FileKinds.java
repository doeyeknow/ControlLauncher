/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;

public final class FileKinds {
    private FileKinds() {
    }

    public static String extension(File file) {
        String lowerCase;
        int iLastIndexOf;
        return (file != null && (iLastIndexOf = (lowerCase = file.getName().toLowerCase(Locale.US)).lastIndexOf(46)) >= 0 && iLastIndexOf < lowerCase.length() + (-1)) ? lowerCase.substring(iLastIndexOf + 1) : "";
    }

    public static boolean isXml(File file) {
        String strExtension = extension(file);
        if (strExtension.equals("xml") || strExtension.equals("svg") || strExtension.equals("xhtml")) {
            return true;
        }
        return headText(file, 256).trim().startsWith("<?xml");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:121:0x01d7  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    public static boolean isTextLike(File file) {
        byte b;
        if (file == null || file.isDirectory()) {
            return false;
        }
        String strExtension = extension(file);
        switch (strExtension.hashCode()) {
            case -1237894073:
                if (strExtension.equals("gradle")) {
                    b = 28;
                } else {
                    b = -1;
                }
                break;
            case -926053069:
                if (strExtension.equals("properties")) {
                    b = 22;
                } else {
                    b = -1;
                }
                break;
            case 99:
                if (strExtension.equals("c")) {
                    b = 14;
                } else {
                    b = -1;
                }
                break;
            case 104:
                if (strExtension.equals("h")) {
                    b = 17;
                } else {
                    b = -1;
                }
                break;
            case 3168:
                if (strExtension.equals("cc")) {
                    b = 16;
                } else {
                    b = -1;
                }
                break;
            case 3401:
                if (strExtension.equals("js")) {
                    b = 9;
                } else {
                    b = -1;
                }
                break;
            case 3433:
                if (strExtension.equals("kt")) {
                    b = ConstantPoolEntry.CP_NameAndType;
                } else {
                    b = -1;
                }
                break;
            case 3479:
                if (strExtension.equals("md")) {
                    b = 1;
                } else {
                    b = -1;
                }
                break;
            case 3593:
                if (strExtension.equals("py")) {
                    b = 19;
                } else {
                    b = -1;
                }
                break;
            case 3669:
                if (strExtension.equals("sh")) {
                    b = 20;
                } else {
                    b = -1;
                }
                break;
            case 3711:
                if (strExtension.equals("ts")) {
                    b = 10;
                } else {
                    b = -1;
                }
                break;
            case 98404:
                if (strExtension.equals("cfg")) {
                    b = 33;
                } else {
                    b = -1;
                }
                break;
            case 98723:
                if (strExtension.equals("cpp")) {
                    b = 15;
                } else {
                    b = -1;
                }
                break;
            case 98819:
                if (strExtension.equals("css")) {
                    b = 8;
                } else {
                    b = -1;
                }
                break;
            case 98822:
                if (strExtension.equals("csv")) {
                    b = 26;
                } else {
                    b = -1;
                }
                break;
            case 100589:
                if (strExtension.equals("env")) {
                    b = 31;
                } else {
                    b = -1;
                }
                break;
            case 103528:
                if (strExtension.equals("hpp")) {
                    b = 18;
                } else {
                    b = -1;
                }
                break;
            case 103649:
                if (strExtension.equals("htm")) {
                    b = 6;
                } else {
                    b = -1;
                }
                break;
            case 104420:
                if (strExtension.equals("ini")) {
                    b = 23;
                } else {
                    b = -1;
                }
                break;
            case 106538:
                if (strExtension.equals("kts")) {
                    b = 13;
                } else {
                    b = -1;
                }
                break;
            case 107332:
                if (strExtension.equals("log")) {
                    b = 2;
                } else {
                    b = -1;
                }
                break;
            case 111277:
                if (strExtension.equals("pro")) {
                    b = 29;
                } else {
                    b = -1;
                }
                break;
            case 114126:
                if (strExtension.equals("sql")) {
                    b = 34;
                } else {
                    b = -1;
                }
                break;
            case 114276:
                if (strExtension.equals("svg")) {
                    b = 27;
                } else {
                    b = -1;
                }
                break;
            case 115312:
                if (strExtension.equals("txt")) {
                    b = 0;
                } else {
                    b = -1;
                }
                break;
            case 118807:
                if (strExtension.equals("xml")) {
                    b = 4;
                } else {
                    b = -1;
                }
                break;
            case 119768:
                if (strExtension.equals("yml")) {
                    b = 25;
                } else {
                    b = -1;
                }
                break;
            case 3016404:
                if (strExtension.equals("bash")) {
                    b = 21;
                } else {
                    b = -1;
                }
                break;
            case 3059492:
                if (strExtension.equals("conf")) {
                    b = 32;
                } else {
                    b = -1;
                }
                break;
            case 3213227:
                if (strExtension.equals("html")) {
                    b = 5;
                } else {
                    b = -1;
                }
                break;
            case 3254818:
                if (strExtension.equals("java")) {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                } else {
                    b = -1;
                }
                break;
            case 3271912:
                if (strExtension.equals("json")) {
                    b = 3;
                } else {
                    b = -1;
                }
                break;
            case 3565914:
                if (strExtension.equals("toml")) {
                    b = 30;
                } else {
                    b = -1;
                }
                break;
            case 3701415:
                if (strExtension.equals("yaml")) {
                    b = 24;
                } else {
                    b = -1;
                }
                break;
            case 106756366:
                if (strExtension.equals("plist")) {
                    b = 36;
                } else {
                    b = -1;
                }
                break;
            case 109548804:
                if (strExtension.equals("smali")) {
                    b = 35;
                } else {
                    b = -1;
                }
                break;
            case 114035747:
                if (strExtension.equals("xhtml")) {
                    b = 7;
                } else {
                    b = -1;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 35:
            case 36:
                return true;
            default:
                byte[] bArrHeadBytes = headBytes(file, 4096);
                if (bArrHeadBytes.length == 0) {
                    return file.length() == 0;
                }
                int i = 0;
                for (byte b2 : bArrHeadBytes) {
                    int i2 = b2 & 255;
                    if (i2 == 0) {
                        return false;
                    }
                    if (i2 == 10 || i2 == 13 || i2 == 9 || ((i2 >= 32 && i2 < 127) || i2 >= 128)) {
                        i++;
                    }
                }
                return (i * 100) / bArrHeadBytes.length >= 95;
        }
    }

    public static boolean isDatabase(File file) {
        if (file == null || file.isDirectory()) {
            return false;
        }
        String strExtension = extension(file);
        if (strExtension.equals("db") || strExtension.equals("sqlite") || strExtension.equals("sqlite3") || strExtension.equals("db3")) {
            return true;
        }
        return headText(file, 16).startsWith("SQLite format 3");
    }

    public static boolean isRunnable(File file) {
        if (file == null || file.isDirectory()) {
            return false;
        }
        String strExtension = extension(file);
        if (strExtension.equals("sh") || strExtension.equals("bash")) {
            return true;
        }
        if (strExtension.equals("so") || strExtension.equals(ArchiveStreamFactory.APK) || strExtension.equals("dex")) {
            return false;
        }
        byte[] bArrHeadBytes = headBytes(file, 4);
        if (bArrHeadBytes.length >= 4 && bArrHeadBytes[0] == 127 && bArrHeadBytes[1] == 69 && bArrHeadBytes[2] == 76 && bArrHeadBytes[3] == 70) {
            return true;
        }
        if (bArrHeadBytes.length >= 2 && bArrHeadBytes[0] == 35 && bArrHeadBytes[1] == 33) {
            return true;
        }
        return file.canExecute() && strExtension.isEmpty();
    }

    public static boolean isScript(File file) {
        String strExtension = extension(file);
        if (strExtension.equals("sh") || strExtension.equals("bash")) {
            return true;
        }
        byte[] bArrHeadBytes = headBytes(file, 2);
        return bArrHeadBytes.length >= 2 && bArrHeadBytes[0] == 35 && bArrHeadBytes[1] == 33;
    }

    private static byte[] headBytes(File file, int i) {
        if (file == null) {
            return new byte[0];
        }
        try {
            FileInputStream fileInputStream = new FileInputStream(file);
            try {
                byte[] bArr = new byte[i];
                int i2 = fileInputStream.read(bArr);
                if (i2 <= 0) {
                    byte[] bArr2 = new byte[0];
                    fileInputStream.close();
                    return bArr2;
                }
                byte[] bArr3 = new byte[i2];
                System.arraycopy(bArr, 0, bArr3, 0, i2);
                fileInputStream.close();
                return bArr3;
            } catch (Throwable th) {
                try {
                    fileInputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
            return new byte[0];
        }
    }

    private static String headText(File file, int i) {
        return new String(headBytes(file, i), StandardCharsets.UTF_8);
    }
}
