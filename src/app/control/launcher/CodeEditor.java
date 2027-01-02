/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Editable;
import android.text.style.ForegroundColorSpan;
import android.text.style.ReplacementSpan;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.eac.EACTags;

public final class CodeEditor {
    public static final int C_ATTR = -10929;
    public static final int C_COMMENT = -8747367;
    public static final int C_KEY = -10177034;
    public static final int C_KEYWORD = -3697942;
    public static final int C_NUMBER = -18611;
    public static final int C_STRING = -6501275;
    public static final int C_TAG = -11549705;
    public static final int C_TYPE = -11684180;
    private static final String KEYWORDS = "abstract|as|async|await|boolean|break|case|catch|class|const|continue|def|default|delete|do|else|enum|export|extends|false|final|finally|float|for|from|fun|function|goto|if|implements|import|in|instanceof|int|interface|internal|is|lambda|let|long|native|new|null|object|of|package|private|protected|public|return|sealed|short|signed|sizeof|static|struct|super|switch|synchronized|this|throw|throws|transient|true|try|type|typeof|unsigned|val|var|virtual|void|volatile|when|while|yield|None|True|False|and|or|not|pass|raise|with|print|echo|fi|then|done|local";
    private static final Pattern P_COMMENT = Pattern.compile("(?s)/\\*.*?\\*/|//[^\\n]*|#[^\\n]*|<!--.*?-->");
    private static final Pattern P_STRING = Pattern.compile("\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'|`(?:\\\\.|[^`\\\\])*`");
    private static final Pattern P_KEYWORD = Pattern.compile("\\b(?:abstract|as|async|await|boolean|break|case|catch|class|const|continue|def|default|delete|do|else|enum|export|extends|false|final|finally|float|for|from|fun|function|goto|if|implements|import|in|instanceof|int|interface|internal|is|lambda|let|long|native|new|null|object|of|package|private|protected|public|return|sealed|short|signed|sizeof|static|struct|super|switch|synchronized|this|throw|throws|transient|true|try|type|typeof|unsigned|val|var|virtual|void|volatile|when|while|yield|None|True|False|and|or|not|pass|raise|with|print|echo|fi|then|done|local)\\b");
    private static final Pattern P_NUMBER = Pattern.compile("\\b(?:0[xX][0-9a-fA-F_]+|\\d[\\d_]*(?:\\.\\d+)?(?:[eE][+-]?\\d+)?[fFlL]?)\\b");
    private static final Pattern P_JSON_KEY = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"(?=\\s*:)");
    private static final Pattern P_XML_TAG = Pattern.compile("</?[A-Za-z_][\\w:.-]*|/?>|<\\?[^>]*\\?>|<!DOCTYPE[^>]*>");
    private static final Pattern P_XML_ATTR = Pattern.compile("[A-Za-z_][\\w:.-]*(?=\\s*=)");
    private static final Pattern P_TYPE = Pattern.compile("\\b[A-Z][A-Za-z0-9_]*\\b");

    public enum Lang {
        JSON,
        XML,
        CODE,
        PYTHON,
        PLAIN
    }

    private CodeEditor() {
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:133:0x0207  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    public static Lang langFor(String str, String str2) {
        String strSubstring;
        String strTrim = "";
        String lowerCase = str == null ? "" : str.toLowerCase(Locale.US);
        int iLastIndexOf = lowerCase.lastIndexOf(46);
        byte b = 1;
        if (iLastIndexOf < 0) {
            strSubstring = "";
        } else {
            strSubstring = lowerCase.substring(iLastIndexOf + 1);
        }
        // 3.354 syntax for css/html/yaml/sql/sh/ini/csv/log family
        if (strSubstring.equals("css") || strSubstring.equals("scss") || strSubstring.equals("less")
                || strSubstring.equals("sql") || strSubstring.equals("sh") || strSubstring.equals("bash")
                || strSubstring.equals("yaml") || strSubstring.equals("yml") || strSubstring.equals("toml")
                || strSubstring.equals("ini") || strSubstring.equals("csv") || strSubstring.equals("log")
                || strSubstring.equals("java") || strSubstring.equals("kt") || strSubstring.equals("kts")
                || strSubstring.equals("js") || strSubstring.equals("ts") || strSubstring.equals("tsx")
                || strSubstring.equals("jsx")) return Lang.CODE;
        if (strSubstring.equals("html") || strSubstring.equals("htm")) return Lang.XML;
        if (strSubstring.equals("py") || strSubstring.equals("rb")) return Lang.PYTHON;
        switch (strSubstring.hashCode()) {
            case -1237894073:
                if (!strSubstring.equals("gradle")) {
                    b = -1;
                } else {
                    b = 37;
                }
                break;
            case -1237466098:
                if (!strSubstring.equals("groovy")) {
                    b = -1;
                } else {
                    b = 38;
                }
                break;
            case 99:
                if (!strSubstring.equals("c")) {
                    b = -1;
                } else {
                    b = 20;
                }
                break;
            case 104:
                if (!strSubstring.equals("h")) {
                    b = -1;
                } else {
                    b = 23;
                }
                break;
            case 3168:
                if (!strSubstring.equals("cc")) {
                    b = -1;
                } else {
                    b = 22;
                }
                break;
            case 3184:
                if (!strSubstring.equals("cs")) {
                    b = -1;
                } else {
                    b = 25;
                }
                break;
            case 3304:
                if (!strSubstring.equals("go")) {
                    b = -1;
                } else {
                    b = 26;
                }
                break;
            case 3401:
                if (!strSubstring.equals("js")) {
                    b = -1;
                } else {
                    b = 16;
                }
                break;
            case 3433:
                if (!strSubstring.equals("kt")) {
                    b = -1;
                } else {
                    b = 14;
                }
                break;
            case 3593:
                if (!strSubstring.equals("py")) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            case 3632:
                if (!strSubstring.equals("rb")) {
                    b = -1;
                } else {
                    b = 30;
                }
                break;
            case 3649:
                if (!strSubstring.equals("rs")) {
                    b = -1;
                } else {
                    b = 27;
                }
                break;
            case 3669:
                if (!strSubstring.equals("sh")) {
                    b = -1;
                } else {
                    b = 31;
                }
                break;
            case 3711:
                if (!strSubstring.equals("ts")) {
                    b = -1;
                } else {
                    b = 17;
                }
                break;
            case 98723:
                if (!strSubstring.equals("cpp")) {
                    b = -1;
                } else {
                    b = 21;
                }
                break;
            case 98819:
                if (!strSubstring.equals("css")) {
                    b = -1;
                } else {
                    b = 33;
                }
                break;
            case 103528:
                if (!strSubstring.equals("hpp")) {
                    b = -1;
                } else {
                    b = 24;
                }
                break;
            case 103649:
                if (!strSubstring.equals("htm")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 105551:
                if (!strSubstring.equals("jsx")) {
                    b = -1;
                } else {
                    b = 19;
                }
                break;
            case 106538:
                if (!strSubstring.equals("kts")) {
                    b = -1;
                } else {
                    b = 15;
                }
                break;
            case 110968:
                if (!strSubstring.equals("php")) {
                    b = -1;
                } else {
                    b = 29;
                }
                break;
            case 111502:
                if (!strSubstring.equals("pyw")) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
            case 114126:
                if (!strSubstring.equals("sql")) {
                    b = -1;
                } else {
                    b = 35;
                }
                break;
            case 114276:
                if (!strSubstring.equals("svg")) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 115161:
                if (!strSubstring.equals("tsx")) {
                    b = -1;
                } else {
                    b = 18;
                }
                break;
            case 118807:
                if (!strSubstring.equals("xml")) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case 119768:
                if (!strSubstring.equals("yml")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_NameAndType;
                }
                break;
            case 3016404:
                if (!strSubstring.equals("bash")) {
                    b = -1;
                } else {
                    b = 32;
                }
                break;
            case 3213227:
                if (!strSubstring.equals("html")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case 3254818:
                if (!strSubstring.equals("java")) {
                    b = -1;
                } else {
                    b = 13;
                }
                break;
            case 3271912:
                if (!strSubstring.equals("json")) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case 3524784:
                if (!strSubstring.equals("scss")) {
                    b = -1;
                } else {
                    b = 34;
                }
                break;
            case 3701415:
                if (!strSubstring.equals("yaml")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                }
                break;
            case 101429371:
                if (!strSubstring.equals("jsonc")) {
                    b = -1;
                }
                break;
            case 106756366:
                if (!strSubstring.equals("plist")) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case 109250886:
                if (!strSubstring.equals("scala")) {
                    b = -1;
                } else {
                    b = 39;
                }
                break;
            case 109548804:
                if (!strSubstring.equals("smali")) {
                    b = -1;
                } else {
                    b = 36;
                }
                break;
            case 109854227:
                if (!strSubstring.equals("swift")) {
                    b = -1;
                } else {
                    b = 28;
                }
                break;
            case 114035747:
                if (!strSubstring.equals("xhtml")) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case 1631872387:
                if (!strSubstring.equals("webmanifest")) {
                    b = -1;
                } else {
                    b = 2;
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
                return Lang.JSON;
            case 3:
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
                return Lang.XML;
            case 9:
            case 10:
            case 11:
            case 12:
                return Lang.PYTHON;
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
            case EACTags.APPLICATION_EFFECTIVE_DATE /* 37 */:
            case EACTags.CARD_EFFECTIVE_DATE /* 38 */:
            case EACTags.INTERCHANGE_CONTROL /* 39 */:
                return Lang.CODE;
            default:
                if (str2 != null) {
                    strTrim = str2.trim();
                }
                if (strTrim.startsWith("<?xml") || strTrim.startsWith("<!DOCTYPE") || strTrim.startsWith("<html")) {
                    return Lang.XML;
                }
                if (strTrim.startsWith("{") || strTrim.startsWith("[")) {
                    return Lang.JSON;
                }
                return Lang.PLAIN;
        }
    }

    public static final class Hl {
        public final int color;
        public final int end;
        public final int start;

        Hl(int i, int i2, int i3) {
            this.start = i;
            this.end = i2;
            this.color = i3;
        }
    }

    public static List<Hl> computeHighlight(String str, Lang lang) {
        ArrayList arrayList = new ArrayList();
        if (str == null || str.isEmpty() || lang == Lang.PLAIN) {
            return arrayList;
        }
        if (lang == Lang.XML) {
            add(arrayList, P_XML_TAG, str, C_TAG);
            add(arrayList, P_XML_ATTR, str, C_ATTR);
            add(arrayList, P_STRING, str, C_STRING);
            add(arrayList, Pattern.compile("(?s)<!--.*?-->"), str, C_COMMENT);
            return arrayList;
        }
        if (lang == Lang.JSON) {
            add(arrayList, P_STRING, str, C_STRING);
            add(arrayList, P_JSON_KEY, str, C_KEY);
            add(arrayList, P_NUMBER, str, C_NUMBER);
            add(arrayList, Pattern.compile("\\b(?:true|false|null)\\b"), str, C_KEYWORD);
            return arrayList;
        }
        add(arrayList, P_TYPE, str, C_TYPE);
        add(arrayList, P_KEYWORD, str, C_KEYWORD);
        add(arrayList, P_NUMBER, str, C_NUMBER);
        add(arrayList, P_STRING, str, C_STRING);
        add(arrayList, P_COMMENT, str, C_COMMENT);
        return arrayList;
    }

    private static void add(List<Hl> list, Pattern pattern, String str, int i) {
        Matcher matcher = pattern.matcher(str);
        while (matcher.find()) {
            if (matcher.end() > matcher.start()) {
                list.add(new Hl(matcher.start(), matcher.end(), i));
            }
            if (list.size() > 60000) {
                return;
            }
        }
    }

    public static void applyHighlight(Editable editable, List<Hl> list) {
        for (ForegroundColorSpan foregroundColorSpan : (ForegroundColorSpan[]) editable.getSpans(0, editable.length(), ForegroundColorSpan.class)) {
            editable.removeSpan(foregroundColorSpan);
        }
        for (Hl hl : list) {
            if (hl.start >= 0 && hl.end <= editable.length() && hl.end > hl.start) {
                editable.setSpan(new ForegroundColorSpan(hl.color), hl.start, hl.end, 33);
            }
        }
    }

    public static final class Fold {
        public final int end;
        public final String label;
        public final int line;
        public final int lines;
        public final int start;

        Fold(int i, int i2, int i3, String str, int i4) {
            this.start = i;
            this.end = i2;
            this.line = i3;
            this.label = str;
            this.lines = i4;
        }
    }

    public static List<Fold> computeFolds(String str, Lang lang) {
        ArrayList arrayList = new ArrayList();
        if (str == null || str.isEmpty()) {
            return arrayList;
        }
        if (lang == Lang.XML) {
            xmlFolds(str, arrayList);
        } else if (lang == Lang.PYTHON) {
            indentFolds(str, arrayList);
        } else {
            braceFolds(str, arrayList);
        }
        arrayList.sort(new Comparator() { // from class: app.control.launcher.CodeEditor$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Integer.compare(((CodeEditor.Fold) obj).start, ((CodeEditor.Fold) obj2).start);
            }
        });
        if (arrayList.size() > 2000) {
            return new ArrayList(arrayList.subList(0, 2000));
        }
        return arrayList;
    }

    private static int lineOf(String str, int i) {
        int i2 = 1;
        for (int i3 = 0; i3 < i && i3 < str.length(); i3++) {
            if (str.charAt(i3) == '\n') {
                i2++;
            }
        }
        return i2;
    }

    private static int countLines(String str, int i, int i2) {
        int i3 = 0;
        while (i < i2 && i < str.length()) {
            if (str.charAt(i) == '\n') {
                i3++;
            }
            i++;
        }
        return i3;
    }

    private static String labelOf(String str, int i) {
        int iLastIndexOf = str.lastIndexOf(10, Math.max(0, i - 1)) + 1;
        int iIndexOf = str.indexOf(10, i);
        if (iIndexOf < 0) {
            iIndexOf = str.length();
        }
        String strTrim = str.substring(iLastIndexOf, Math.min(iIndexOf, iLastIndexOf + 64)).trim();
        return strTrim.isEmpty() ? "{…}" : strTrim;
    }

    private static void braceFolds(String str, List<Fold> list) {
        int[] iArr;
        int i;
        int iCountLines;
        int i2;
        int i3;
        ArrayDeque arrayDeque = new ArrayDeque();
        int length = str.length();
        int iSkipString = 0;
        while (iSkipString < length) {
            int iCharAt = str.charAt(iSkipString);
            if (iCharAt == 34 || iCharAt == 39 || iCharAt == 96) {
                iSkipString = skipString(str, iSkipString);
            } else if (iCharAt == 47 && (i3 = iSkipString + 1) < length && str.charAt(i3) == '/') {
                int iIndexOf = str.indexOf(10, iSkipString);
                iSkipString = iIndexOf < 0 ? length : iIndexOf;
            } else if (iCharAt == 47 && (i2 = iSkipString + 1) < length && str.charAt(i2) == '*') {
                int iIndexOf2 = str.indexOf("*/", iSkipString + 2);
                iSkipString = iIndexOf2 < 0 ? length : iIndexOf2 + 2;
            } else {
                int i4 = 123;
                if (iCharAt == 123 || iCharAt == 91 || iCharAt == 40) {
                    arrayDeque.push(new int[]{iSkipString, iCharAt});
                } else if (iCharAt == 125 || iCharAt == 93 || iCharAt == 41) {
                    if (iCharAt != 125) {
                        i4 = iCharAt == 93 ? 91 : 40;
                    }
                    do {
                        if (arrayDeque.isEmpty()) {
                            iArr = null;
                            break;
                        }
                        iArr = (int[]) arrayDeque.pop();
                    } while (iArr[1] != i4);
                    if (iArr != null && iCharAt != 41 && (iCountLines = countLines(str, (i = iArr[0] + 1), iSkipString)) >= 1 && iSkipString > i) {
                        list.add(new Fold(i, iSkipString, lineOf(str, iArr[0]), labelOf(str, iArr[0]), iCountLines));
                    }
                }
                iSkipString++;
            }
        }
    }

    private static int skipString(String str, int i) {
        char cCharAt = str.charAt(i);
        int length = str.length();
        int i2 = i + 1;
        while (i2 < length) {
            char cCharAt2 = str.charAt(i2);
            if (cCharAt2 == '\\') {
                i2 += 2;
            } else {
                if (cCharAt2 == cCharAt) {
                    return i2 + 1;
                }
                if (cCharAt2 == '\n' && cCharAt != '`') {
                    return i2;
                }
                i2++;
            }
        }
        return length;
    }

    private static void xmlFolds(String str, List<Fold> list) {
        Object[] objArr;
        int iIntValue;
        int iStart;
        int iCountLines;
        Matcher matcher = Pattern.compile("<(/?)([A-Za-z_][\\w:.-]*)((?:[^>\"']|\"[^\"]*\"|'[^']*')*?)(/?)>").matcher(str);
        ArrayDeque arrayDeque = new ArrayDeque();
        while (matcher.find()) {
            boolean zEquals = SharePayload.PAGE_PATH.equals(matcher.group(1));
            boolean zEquals2 = SharePayload.PAGE_PATH.equals(matcher.group(4));
            String strGroup = matcher.group(2);
            if (!zEquals2 || zEquals) {
                if (!zEquals) {
                    arrayDeque.push(new Object[]{strGroup, Integer.valueOf(matcher.end()), Integer.valueOf(matcher.start())});
                } else {
                    do {
                        if (arrayDeque.isEmpty()) {
                            objArr = null;
                            break;
                        }
                        objArr = (Object[]) arrayDeque.pop();
                    } while (!strGroup.equals(objArr[0]));
                    if (objArr != null && (iCountLines = countLines(str, (iIntValue = ((Integer) objArr[1]).intValue()), (iStart = matcher.start()))) >= 1 && iStart > iIntValue) {
                        list.add(new Fold(iIntValue, iStart, lineOf(str, ((Integer) objArr[2]).intValue()), "<" + strGroup + ">", iCountLines));
                    }
                }
            }
        }
    }

    private static void indentFolds(String str, List<Fold> list) {
        String strTrim;
        String[] strArrSplit = str.split(StringUtils.LF, -1);
        int[] iArr = new int[strArrSplit.length];
        int length = 0;
        for (int i = 0; i < strArrSplit.length; i++) {
            iArr[i] = length;
            length += strArrSplit[i].length() + 1;
        }
        for (int i2 = 0; i2 < strArrSplit.length - 1; i2++) {
            String str2 = strArrSplit[i2];
            if (!str2.trim().isEmpty()) {
                int iIndentOf = indentOf(str2);
                int i3 = i2 + 1;
                int i4 = i3;
                while (i4 < strArrSplit.length && strArrSplit[i4].trim().isEmpty()) {
                    i4++;
                }
                if (i4 < strArrSplit.length) {
                    if (indentOf(strArrSplit[i4]) > iIndentOf) {
                        int i5 = i4;
                        int i6 = i5;
                        while (i5 < strArrSplit.length) {
                            if (!strArrSplit[i5].trim().isEmpty()) {
                                if (indentOf(strArrSplit[i5]) <= iIndentOf) {
                                    break;
                                } else {
                                    i6 = i5;
                                }
                            }
                            i5++;
                        }
                        if (i6 > i4) {
                            int length2 = iArr[i2] + str2.length();
                            int length3 = iArr[i6] + strArrSplit[i6].length();
                            if (str2.trim().length() > 64) {
                                strTrim = str2.trim().substring(0, 64);
                            } else {
                                strTrim = str2.trim();
                            }
                            list.add(new Fold(length2, length3, i3, strTrim, i6 - i2));
                        }
                    }
                } else {
                    return;
                }
            }
        }
    }

    private static int indentOf(String str) {
        int i = 0;
        while (i < str.length() && (str.charAt(i) == ' ' || str.charAt(i) == '\t')) {
            i += str.charAt(i) == '\t' ? 4 : 1;
        }
        return i;
    }

    public static final class FoldSpan extends ReplacementSpan {
        private final String label;

        public FoldSpan(int i) {
            this.label = " … " + i + (i == 1 ? " line " : " lines ");
        }

        @Override // android.text.style.ReplacementSpan
        public int getSize(Paint paint, CharSequence charSequence, int i, int i2, Paint.FontMetricsInt fontMetricsInt) {
            return (int) paint.measureText(this.label);
        }

        @Override // android.text.style.ReplacementSpan
        public void draw(Canvas canvas, CharSequence charSequence, int i, int i2, float f, int i3, int i4, int i5, Paint paint) {
            int color = paint.getColor();
            paint.setColor(CodeEditor.C_KEY);
            canvas.drawText(this.label, f, i4, paint);
            paint.setColor(color);
        }
    }

    public static void setFold(Editable editable, Fold fold, boolean z) {
        for (FoldSpan foldSpan : (FoldSpan[]) editable.getSpans(fold.start, fold.end, FoldSpan.class)) {
            editable.removeSpan(foldSpan);
        }
        if (z && fold.end > fold.start && fold.end <= editable.length()) {
            editable.setSpan(new FoldSpan(fold.lines), fold.start, fold.end, 33);
        }
    }

    public static boolean isFolded(Editable editable, Fold fold) {
        return ((FoldSpan[]) editable.getSpans(fold.start, Math.min(fold.end, editable.length()), FoldSpan.class)).length > 0;
    }

    public static void clearFolds(Editable editable) {
        for (FoldSpan foldSpan : (FoldSpan[]) editable.getSpans(0, editable.length(), FoldSpan.class)) {
            editable.removeSpan(foldSpan);
        }
    }
}
