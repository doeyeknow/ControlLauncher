/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class MjpegParser {
    private static final int BODY = 2;
    private static final int HEADERS = 1;
    private static final int HUNT = 0;
    public static final int MAX_FRAME_BYTES = 2097152;
    public static final int MAX_HEADER_BYTES = 8192;
    private final byte[] delimiter;
    private boolean dropping;
    private boolean ended;
    private final ByteArrayOutputStream buf = new ByteArrayOutputStream();
    private int state = 0;
    private int partContentLength = -1;

    public MjpegParser(String str) {
        if (str == null || str.isEmpty()) {
            throw new IllegalArgumentException("MJPEG boundary required");
        }
        this.delimiter = ("--" + str).getBytes(StandardCharsets.ISO_8859_1);
    }

    public static String boundaryFromContentType(String str) {
        int iIndexOf;
        String strSubstring;
        if (str == null || (iIndexOf = str.toLowerCase().indexOf("boundary=")) < 0) {
            return null;
        }
        int length = iIndexOf + "boundary=".length();
        while (length < str.length() && str.charAt(length) == ' ') {
            length++;
        }
        if (length < str.length() && str.charAt(length) == '\"') {
            int i = length + 1;
            int iIndexOf2 = str.indexOf(34, i);
            if (iIndexOf2 < 0) {
                return null;
            }
            strSubstring = str.substring(i, iIndexOf2);
        } else {
            int i2 = length;
            while (i2 < str.length() && str.charAt(i2) != ';' && str.charAt(i2) != ' ' && str.charAt(i2) != '\t') {
                i2++;
            }
            strSubstring = str.substring(length, i2);
        }
        String strTrim = strSubstring.trim();
        if (strTrim.isEmpty()) {
            return null;
        }
        return strTrim;
    }

    public boolean isEnded() {
        return this.ended;
    }

    public List<byte[]> feed(byte[] bArr, int i, int i2) {
        int i3;
        ArrayList arrayList = new ArrayList();
        if (this.ended || i2 <= 0) {
            return arrayList;
        }
        this.buf.write(bArr, i, i2);
        while (!this.ended) {
            byte[] byteArray = this.buf.toByteArray();
            if (this.state == 0) {
                int iIndexOf = indexOf(byteArray, 0, byteArray.length, this.delimiter);
                if (iIndexOf < 0) {
                    compact(byteArray.length - Math.min(byteArray.length, this.delimiter.length - 1));
                    break;
                }
                int length = iIndexOf + this.delimiter.length;
                int i4 = length + 1;
                if (i4 >= byteArray.length) {
                    break;
                }
                if (byteArray[length] == 45 && byteArray[i4] == 45) {
                    this.ended = true;
                    break;
                }
                if (byteArray[length] == 13) {
                    length = i4;
                }
                if (length < byteArray.length && byteArray[length] == 10) {
                    length++;
                }
                compact(length);
                this.state = 1;
            } else if (this.state == 1) {
                int iFindBlankLine = findBlankLine(byteArray);
                if (iFindBlankLine < 0) {
                    if (byteArray.length <= 8192) {
                        break;
                    }
                    this.buf.reset();
                    this.state = 0;
                    break;
                }
                this.partContentLength = parsePartLength(new String(byteArray, 0, iFindBlankLine, StandardCharsets.ISO_8859_1));
                int i5 = iFindBlankLine + 3;
                if (i5 < byteArray.length && byteArray[iFindBlankLine] == 13 && byteArray[iFindBlankLine + 1] == 10 && byteArray[iFindBlankLine + 2] == 13 && byteArray[i5] == 10) {
                    i5 = iFindBlankLine + 4;
                } else {
                    int i6 = iFindBlankLine + 1;
                    if (i6 < byteArray.length && byteArray[iFindBlankLine] == 10 && byteArray[i6] == 10) {
                        i5 = iFindBlankLine + 2;
                    } else {
                        int i7 = iFindBlankLine + 2;
                        if (i7 >= byteArray.length || byteArray[iFindBlankLine] != 10 || byteArray[i6] != 13 || byteArray[i7] != 10) {
                            i5 = i6;
                        }
                    }
                }
                compact(i5);
                this.dropping = false;
                this.state = 2;
            } else if (this.partContentLength >= 0) {
                if (byteArray.length < this.partContentLength) {
                    break;
                }
                byte[] bArrCopyOf = Arrays.copyOf(byteArray, this.partContentLength);
                compact(this.partContentLength);
                if (!this.dropping) {
                    emit(arrayList, bArrCopyOf);
                }
                this.state = 0;
            } else {
                int iIndexOf2 = indexOf(byteArray, 0, byteArray.length, this.delimiter);
                if (iIndexOf2 < 0) {
                    if (byteArray.length <= this.delimiter.length + 2097152) {
                        break;
                    }
                    this.dropping = true;
                    compact(byteArray.length - (this.delimiter.length - 1));
                    break;
                }
                if (iIndexOf2 >= 2 && byteArray[iIndexOf2 - 2] == 13 && byteArray[iIndexOf2 - 1] == 10) {
                    i3 = iIndexOf2 - 2;
                } else if (iIndexOf2 >= 1 && byteArray[iIndexOf2 - 1] == 10) {
                    i3 = iIndexOf2 - 1;
                } else {
                    i3 = iIndexOf2;
                }
                byte[] bArrCopyOf2 = Arrays.copyOf(byteArray, i3);
                compact(iIndexOf2);
                if (!this.dropping) {
                    emit(arrayList, bArrCopyOf2);
                }
                this.dropping = false;
                this.state = 0;
            }
        }
        return arrayList;
    }

    private void emit(List<byte[]> list, byte[] bArr) {
        if (bArr.length >= 2 && bArr[0] == -1 && bArr[1] == -40) {
            list.add(bArr);
        }
    }

    private void compact(int i) {
        if (i <= 0) {
            return;
        }
        byte[] byteArray = this.buf.toByteArray();
        this.buf.reset();
        if (i < byteArray.length) {
            this.buf.write(byteArray, i, byteArray.length - i);
        }
    }

    private static int findBlankLine(byte[] bArr) {
        for (int i = 0; i < bArr.length; i++) {
            if (bArr[i] == 10) {
                if (i >= 1) {
                    int i2 = i - 1;
                    if (bArr[i2] == 10) {
                        return i2;
                    }
                }
                if (i >= 3 && bArr[i - 1] == 13 && bArr[i - 2] == 10) {
                    int i3 = i - 3;
                    if (bArr[i3] == 13) {
                        return i3;
                    }
                }
                if (i >= 2 && bArr[i - 1] == 13) {
                    int i4 = i - 2;
                    if (bArr[i4] == 10) {
                        return i4;
                    }
                }
            }
        }
        return -1;
    }

    private static int parsePartLength(String str) {
        int iIndexOf = str.toLowerCase().indexOf("content-length:");
        if (iIndexOf < 0) {
            return -1;
        }
        int length = iIndexOf + "content-length:".length();
        while (length < str.length() && (str.charAt(length) == ' ' || str.charAt(length) == '\t')) {
            length++;
        }
        int i = length;
        while (i < str.length() && Character.isDigit(str.charAt(i))) {
            i++;
        }
        if (i == length) {
            return -1;
        }
        try {
            long j = Long.parseLong(str.substring(length, i));
            if (j < 0 || j > 2097152) {
                return -1;
            }
            return (int) j;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static int indexOf(byte[] bArr, int i, int i2, byte[] bArr2) {
        while (bArr2.length + i <= i2) {
            for (int i3 = 0; i3 < bArr2.length; i3++) {
                if (bArr[i + i3] != bArr2[i3]) {
                    i++;
                }
            }
            return i;
        }
        return -1;
    }
}
