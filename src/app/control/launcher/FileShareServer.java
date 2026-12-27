/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.CharEncoding;
import org.apache.commons.lang3.StringUtils;

public final class FileShareServer {
    private static final int BUFFER = 65536;
    private static final int MAX_HEADERS = 16384;
    private static final int MAX_LINE = 4096;
    private Thread acceptThread;
    private final InetAddress bindAddr;
    private final Set<Socket> clients = Collections.synchronizedSet(new HashSet());
    private final File root;
    private volatile boolean running;
    private ServerSocket server;
    private final String token;

    public FileShareServer(InetAddress inetAddress, File file, String str) {
        this.bindAddr = inetAddress;
        this.root = file;
        this.token = str;
    }

    public synchronized void start() throws IOException {
        if (this.running) {
            return;
        }
        this.server = new ServerSocket();
        this.server.setReuseAddress(true);
        this.server.bind(new InetSocketAddress(this.bindAddr, 0));
        this.running = true;
        this.acceptThread = new Thread(new Runnable() { // from class: app.control.launcher.FileShareServer$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                FileShareServer.this.acceptLoop();
            }
        }, "file-share-accept");
        this.acceptThread.setDaemon(true);
        this.acceptThread.start();
    }

    public synchronized int port() {
        return this.server != null ? this.server.getLocalPort() : -1;
    }

    public synchronized void stop() {
        this.running = false;
        try {
            if (this.server != null) {
                this.server.close();
            }
        } catch (IOException e) {
        }
        synchronized (this.clients) {
            Iterator<Socket> it = this.clients.iterator();
            while (it.hasNext()) {
                try {
                    it.next().close();
                } catch (IOException e2) {
                }
            }
            this.clients.clear();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acceptLoop() {
        while (this.running) {
            try {
                final Socket socketAccept = this.server.accept();
                this.clients.add(socketAccept);
                Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.FileShareServer$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        FileShareServer.this.lambda$acceptLoop$0(socketAccept);
                    }
                }, "file-share-client");
                thread.setDaemon(true);
                thread.start();
            } catch (IOException e) {
                if (this.running) {
                    this.running = false;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: serve, reason: merged with bridge method [inline-methods] */
    public void lambda$acceptLoop$0(Socket socket) {
        try {
            socket.setSoTimeout(30000);
            BufferedInputStream bufferedInputStream = new BufferedInputStream(socket.getInputStream());
            BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(socket.getOutputStream());
            String line = readLine(bufferedInputStream, 4096);
            if (line == null) {
                this.clients.remove(socket);
                try {
                    socket.close();
                    return;
                } catch (IOException e) {
                    return;
                }
            }
            String[] strArrSkipHeaders = skipHeaders(bufferedInputStream);
            String str = strArrSkipHeaders[0];
            String[] strArrSplit = line.split(StringUtils.SPACE);
            if (strArrSplit.length < 2) {
                send404(bufferedOutputStream, false);
                this.clients.remove(socket);
                try {
                    socket.close();
                    return;
                } catch (IOException e2) {
                    return;
                }
            }
            String str2 = strArrSplit[0];
            boolean zEquals = "HEAD".equals(str2);
            if ("POST".equals(str2)) {
                handlePost(bufferedInputStream, bufferedOutputStream, strArrSplit[1], strArrSkipHeaders);
                this.clients.remove(socket);
                try {
                    socket.close();
                    return;
                } catch (IOException e3) {
                    return;
                }
            }
            if (!"GET".equals(str2) && !zEquals) {
                send404(bufferedOutputStream, zEquals);
                this.clients.remove(socket);
                try {
                    socket.close();
                    return;
                } catch (IOException e4) {
                    return;
                }
            }
            File fileResolveRequest = resolveRequest(this.root, this.token, strArrSplit[1]);
            if (fileResolveRequest != null && fileResolveRequest.exists()) {
                if (fileResolveRequest.isDirectory()) {
                    byte[] bytes = listingHtml(this.root, this.token, fileResolveRequest).getBytes(StandardCharsets.UTF_8);
                    sendHeaders(bufferedOutputStream, 200, "OK", "text/html; charset=utf-8", bytes.length, null, null);
                    if (!zEquals) {
                        bufferedOutputStream.write(bytes);
                    }
                } else {
                    sendFile(bufferedOutputStream, fileResolveRequest, zEquals, str);
                }
                bufferedOutputStream.flush();
                this.clients.remove(socket);
                socket.close();
                return;
            }
            send404(bufferedOutputStream, zEquals);
            this.clients.remove(socket);
            try {
                socket.close();
            } catch (IOException e5) {
            }
        } catch (IOException e7) {
            // M2: jadx's inner empty catch made this cleanup unreachable and
            // leaked the socket on I/O errors; let IOExceptions reach it.
            this.clients.remove(socket);
            try {
                socket.close();
            } catch (IOException e8) {
            }
        } catch (Throwable th) {
            this.clients.remove(socket);
            try {
                socket.close();
            } catch (IOException e8) {
            }
            throw th;
        }
    }

    private void sendFile(OutputStream outputStream, File file, boolean z, String str) throws IOException {
        int i;
        long length = file.length();
        long[] range = parseRange(str, length);
        String str2 = "attachment; filename=\"" + file.getName() + "\"";
        if (range != null) {
            long j = (range[1] - range[0]) + 1;
            sendHeaders(outputStream, 206, "Partial Content", mime(file.getName()), j, str2, "bytes " + range[0] + "-" + range[1] + SharePayload.PAGE_PATH + length);
            if (z) {
                return;
            }
            RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
            try {
                randomAccessFile.seek(range[0]);
                byte[] bArr = new byte[65536];
                long j2 = j;
                for (int i2 = 65536; j2 > 0 && (i = randomAccessFile.read(bArr, 0, (int) Math.min(i2, j2))) != -1; i2 = 65536) {
                    outputStream.write(bArr, 0, i);
                    j2 -= (long) i;
                }
                randomAccessFile.close();
                return;
            } catch (Throwable th) {
                try {
                    randomAccessFile.close();
                    throw th;
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                    throw th;
                }
            }
        }
        sendHeaders(outputStream, 200, "OK", mime(file.getName()), length, str2, null);
        if (z) {
            return;
        }
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            byte[] bArr2 = new byte[65536];
            while (true) {
                int i3 = fileInputStream.read(bArr2);
                if (i3 != -1) {
                    outputStream.write(bArr2, 0, i3);
                } else {
                    fileInputStream.close();
                    return;
                }
            }
        } catch (Throwable th3) {
            try {
                fileInputStream.close();
                throw th3;
            } catch (Throwable th4) {
                th3.addSuppressed(th4);
                throw th3;
            }
        }
    }

    private void send404(OutputStream outputStream, boolean z) throws IOException {
        byte[] bytes = "Not found.".getBytes(StandardCharsets.UTF_8);
        sendHeaders(outputStream, 404, "Not Found", "text/plain; charset=utf-8", bytes.length, null, null);
        if (!z) {
            outputStream.write(bytes);
        }
        outputStream.flush();
    }

    private void sendHeaders(OutputStream outputStream, int i, String str, String str2, long j, String str3, String str4) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 ").append(i).append(' ').append(str).append("\r\n");
        sb.append("Content-Type: ").append(str2).append("\r\n");
        sb.append("Content-Length: ").append(j).append("\r\n");
        sb.append("Accept-Ranges: bytes\r\n");
        if (str4 != null) {
            sb.append("Content-Range: ").append(str4).append("\r\n");
        }
        if (str3 != null) {
            sb.append("Content-Disposition: ").append(str3).append("\r\n");
        }
        sb.append("Connection: close\r\n\r\n");
        outputStream.write(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String readLine(InputStream inputStream, int i) throws IOException {
        int i2;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        int i3 = 0;
        boolean z = false;
        while (true) {
            i2 = inputStream.read();
            if (i2 == -1) {
                break;
            }
            i3++;
            if (i3 > i) {
                return null;
            }
            if (i2 == 10) {
                break;
            }
            if (z) {
                byteArrayOutputStream.write(13);
            }
            if (i2 != 13) {
                z = false;
            } else {
                z = true;
            }
            if (!z) {
                byteArrayOutputStream.write(i2);
            }
        }
        if (i2 == -1 && byteArrayOutputStream.size() == 0) {
            return null;
        }
        return byteArrayOutputStream.toString(StandardCharsets.UTF_8.name());
    }

    private String[] skipHeaders(InputStream inputStream) throws IOException {
        String[] strArr = new String[3];
        int length = 0;
        while (true) {
            String line = readLine(inputStream, 4096);
            if (line == null || line.isEmpty()) {
                break;
            }
            length += line.length();
            if (length > 16384) {
                return strArr;
            }
            String lowerCase = line.toLowerCase(Locale.US);
            if (lowerCase.startsWith("range:")) {
                strArr[0] = line.substring(6).trim();
            } else if (lowerCase.startsWith("content-length:")) {
                strArr[1] = line.substring(15).trim();
            } else if (lowerCase.startsWith("content-type:")) {
                strArr[2] = line.substring(13).trim();
            }
        }
        return strArr;
    }

    private void handlePost(InputStream inputStream, OutputStream outputStream, String str, String[] strArr) throws IOException {
        String strSubstring = "";
        if (str == null) {
            str = "";
        }
        int iIndexOf = str.indexOf(63);
        if (iIndexOf >= 0) {
            strSubstring = str.substring(iIndexOf + 1);
            str = str.substring(0, iIndexOf);
        }
        long j = parseLong(strArr[1]);
        if ("/__upload".equals(str)) {
            handleUpload(inputStream, outputStream, parseForm(strSubstring), j);
        } else if ("/__action".equals(str)) {
            handleAction(outputStream, parseForm(readBody(inputStream, j, 65536)));
        } else {
            send404(outputStream, false);
        }
    }

    private void handleAction(OutputStream outputStream, Map<String, String> map) throws IOException {
        String orDefault = map.getOrDefault("op", "");
        String string = SentReplies.FAILED;
        boolean z = false;
        try {
            boolean zCopyTree = true;
            if ("mkdir".equals(orDefault)) {
                File fileResolveRel = resolveRel(this.root, map.getOrDefault("dir", ""));
                String strSanitizeName = sanitizeName(map.get(FinderChrome.SORT_NAME));
                if (fileResolveRel == null || !fileResolveRel.isDirectory() || strSanitizeName == null || !new File(fileResolveRel, strSanitizeName).mkdirs()) {
                    zCopyTree = false;
                }
                string = zCopyTree ? "folder created" : "could not create folder";
                z = zCopyTree;
            } else if ("rename".equals(orDefault)) {
                File fileResolveRel2 = resolveRel(this.root, map.getOrDefault("path", ""));
                String strSanitizeName2 = sanitizeName(map.get(FinderChrome.SORT_NAME));
                if (fileResolveRel2 == null || strSanitizeName2 == null || isRoot(fileResolveRel2) || !fileResolveRel2.renameTo(new File(fileResolveRel2.getParentFile(), strSanitizeName2))) {
                    zCopyTree = false;
                }
                string = zCopyTree ? "renamed" : "rename failed";
                z = zCopyTree;
            } else if ("delete".equals(orDefault)) {
                File fileResolveRel3 = resolveRel(this.root, map.getOrDefault("path", ""));
                if (fileResolveRel3 == null || isRoot(fileResolveRel3) || !deleteTree(fileResolveRel3)) {
                    zCopyTree = false;
                }
                string = zCopyTree ? "deleted" : "delete failed";
                z = zCopyTree;
            } else if ("move".equals(orDefault) || "copy".equals(orDefault)) {
                File fileResolveRel4 = resolveRel(this.root, map.getOrDefault("path", ""));
                File fileResolveRel5 = resolveRel(this.root, map.getOrDefault("dest", ""));
                if (fileResolveRel4 != null && fileResolveRel5 != null && fileResolveRel5.isDirectory() && !isRoot(fileResolveRel4)) {
                    File file = new File(fileResolveRel5, fileResolveRel4.getName());
                    if ("copy".equals(orDefault)) {
                        zCopyTree = copyTree(fileResolveRel4, file);
                    } else if (!fileResolveRel4.renameTo(file) && (!copyTree(fileResolveRel4, file) || !deleteTree(fileResolveRel4))) {
                        zCopyTree = false;
                    }
                } else {
                    zCopyTree = false;
                }
                string = (zCopyTree ? new StringBuilder().append(orDefault).append(" done") : new StringBuilder().append(orDefault).append(" failed")).toString();
                z = zCopyTree;
            }
        } catch (Exception e) {
        }
        sendJson(outputStream, z, string);
    }

    private void handleUpload(InputStream inputStream, OutputStream outputStream, Map<String, String> map, long j) throws IOException {
        int i;
        File fileResolveRel = resolveRel(this.root, map.getOrDefault("dir", ""));
        String strSanitizeName = sanitizeName(map.get(FinderChrome.SORT_NAME));
        if (fileResolveRel == null || !fileResolveRel.isDirectory() || strSanitizeName == null || j < 0) {
            sendJson(outputStream, false, "upload refused");
            return;
        }
        File fileUniqueFile = uniqueFile(fileResolveRel, strSanitizeName);
        FileOutputStream fileOutputStream = new FileOutputStream(fileUniqueFile);
        try {
            byte[] bArr = new byte[65536];
            while (j > 0 && (i = inputStream.read(bArr, 0, (int) Math.min(65536, j))) != -1) {
                fileOutputStream.write(bArr, 0, i);
                j -= (long) i;
            }
            fileOutputStream.close();
            sendJson(outputStream, true, "uploaded " + fileUniqueFile.getName());
        } catch (Throwable th) {
            try {
                fileOutputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private void sendJson(OutputStream outputStream, boolean z, String str) throws IOException {
        byte[] bytes = ("{\"ok\":" + z + ",\"msg\":\"" + str.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}").getBytes(StandardCharsets.UTF_8);
        sendHeaders(outputStream, z ? 200 : Ui.DENSITY_MAX, z ? "OK" : "Bad Request", "application/json", bytes.length, null, null);
        outputStream.write(bytes);
        outputStream.flush();
    }

    private static long parseLong(String str) {
        if (str == null) {
            return -1L;
        }
        try {
            return Long.parseLong(str.trim());
        } catch (Exception e) {
            return -1L;
        }
    }

    private static String readBody(InputStream inputStream, long j, int i) throws IOException {
        int i2;
        if (j < 0 || j > i) {
            return "";
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[8192];
        while (j > 0 && (i2 = inputStream.read(bArr, 0, (int) Math.min(8192, j))) != -1) {
            byteArrayOutputStream.write(bArr, 0, i2);
            j -= (long) i2;
        }
        return byteArrayOutputStream.toString(StandardCharsets.UTF_8.name());
    }

    static Map<String, String> parseForm(String str) {
        HashMap map = new HashMap();
        if (str == null) {
            return map;
        }
        for (String str2 : str.split("&")) {
            int iIndexOf = str2.indexOf(61);
            if (iIndexOf >= 0) {
                try {
                    map.put(URLDecoder.decode(str2.substring(0, iIndexOf), CharEncoding.UTF_8), URLDecoder.decode(str2.substring(iIndexOf + 1), CharEncoding.UTF_8));
                } catch (Exception e) {
                }
            }
        }
        return map;
    }

    static String sanitizeName(String str) {
        if (str == null) {
            return null;
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty() || strTrim.equals(".") || strTrim.equals("..") || strTrim.contains(SharePayload.PAGE_PATH) || strTrim.contains("\\")) {
            return null;
        }
        return strTrim;
    }

    private boolean isRoot(File file) {
        try {
            return file.getCanonicalPath().equals(this.root.getCanonicalPath());
        } catch (Exception e) {
            return true;
        }
    }

    private static File uniqueFile(File file, String str) {
        File file2 = new File(file, str);
        if (!file2.exists()) {
            return file2;
        }
        int iLastIndexOf = str.lastIndexOf(46);
        String strSubstring = iLastIndexOf > 0 ? str.substring(0, iLastIndexOf) : str;
        String strSubstring2 = iLastIndexOf > 0 ? str.substring(iLastIndexOf) : "";
        for (int i = 1; i < 1000; i++) {
            file2 = new File(file, strSubstring + " (" + i + ")" + strSubstring2);
            if (!file2.exists()) {
                return file2;
            }
        }
        return file2;
    }

    private static boolean deleteTree(File file) {
        boolean z;
        File[] fileArrListFiles;
        if (!file.isDirectory() || (fileArrListFiles = file.listFiles()) == null) {
            z = true;
        } else {
            z = true;
            for (File file2 : fileArrListFiles) {
                z = deleteTree(file2) && z;
            }
        }
        return file.delete() && z;
    }

    // M2: try-with-resources corrupted by jadx (close+throw in loop).
    private static boolean copyTree(File file, File file2) {
        try {
            if (file.isDirectory()) {
                file2.mkdirs();
                File[] fileArrListFiles = file.listFiles();
                if (fileArrListFiles == null) {
                    return false;
                }
                boolean z = true;
                for (File file3 : fileArrListFiles) {
                    z = copyTree(file3, new File(file2, file3.getName())) && z;
                }
                return z;
            }
            try (FileInputStream fileInputStream = new FileInputStream(file);
                 FileOutputStream fileOutputStream = new FileOutputStream(file2)) {
                byte[] bArr = new byte[65536];
                int i;
                while ((i = fileInputStream.read(bArr)) > 0) {
                    fileOutputStream.write(bArr, 0, i);
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static File resolveRel(File file, String str) {
        try {
            File parentFile = file.isDirectory() ? file : file.getParentFile();
            if (parentFile == null) {
                return null;
            }
            if (str == null) {
                str = "";
            }
            File file2 = str.isEmpty() ? file : new File(parentFile, str);
            String canonicalPath = parentFile.getCanonicalPath();
            String canonicalPath2 = file2.getCanonicalPath();
            if (!canonicalPath2.equals(canonicalPath)) {
                if (!canonicalPath2.startsWith(canonicalPath + File.separator)) {
                    return null;
                }
            }
            if (!file.isDirectory() && !canonicalPath2.equals(file.getCanonicalPath())) {
                return null;
            }
            return file2;
        } catch (Exception e) {
            return null;
        }
    }

    static File resolveRequest(File file, String str, String str2) {
        String strSubstring = "";
        if (str2 == null) {
            str2 = "";
        }
        try {
            int iIndexOf = str2.indexOf(63);
            if (iIndexOf >= 0) {
                str2 = str2.substring(0, iIndexOf);
            }
            if (str == null || str.isEmpty()) {
                if (str2.startsWith(SharePayload.PAGE_PATH)) {
                    str2 = str2.substring(1);
                }
                strSubstring = str2;
            } else {
                String str3 = SharePayload.PAGE_PATH + str;
                if (!str2.equals(str3) && !str2.startsWith(str3 + SharePayload.PAGE_PATH)) {
                    return null;
                }
                if (str2.length() > str3.length()) {
                    strSubstring = str2.substring(str3.length() + 1);
                }
            }
            String strDecode = URLDecoder.decode(strSubstring, StandardCharsets.UTF_8.name());
            File parentFile = file.isDirectory() ? file : file.getParentFile();
            if (parentFile == null) {
                return null;
            }
            File file2 = strDecode.isEmpty() ? file : new File(parentFile, strDecode);
            String canonicalPath = parentFile.getCanonicalPath();
            String canonicalPath2 = file2.getCanonicalPath();
            if (!canonicalPath2.equals(canonicalPath)) {
                if (!canonicalPath2.startsWith(canonicalPath + File.separator)) {
                    return null;
                }
            }
            if (file.isDirectory() || canonicalPath2.equals(file.getCanonicalPath())) {
                return file2;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    static String listingHtml(File file, String str, File file2) {
        String str2 = SharePayload.PAGE_PATH;
        if (str != null && !str.isEmpty()) {
            str2 = SharePayload.PAGE_PATH + str + SharePayload.PAGE_PATH;
        }
        String strRelativePath = relativePath(file, file2);
        StringBuilder sb = new StringBuilder();
        sb.append("<!doctype html><html><head><meta charset=\"utf-8\">");
        sb.append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">");
        sb.append("<title>Control files</title><style>");
        sb.append("body{font-family:system-ui,sans-serif;margin:0;background:#111;color:#eee}");
        sb.append("header{padding:16px;background:#1c1c1e;position:sticky;top:0}");
        sb.append("h1{font-size:20px;margin:0 0 8px} a{color:#7db4ff;text-decoration:none}");
        sb.append(".bar{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}");
        sb.append("button,.up{background:#2c2c2e;color:#eee;border:1px solid #444;border-radius:8px;padding:8px 12px;cursor:pointer}");
        sb.append("input[type=search]{background:#2c2c2e;color:#eee;border:1px solid #444;border-radius:8px;padding:8px}");
        sb.append("table{width:100%;border-collapse:collapse}td,th{padding:10px;border-bottom:1px solid #333;text-align:left}");
        sb.append(".acts button{padding:4px 8px;margin-right:4px}.dim{color:#aaa;font-size:13px}");
        sb.append("#prog{height:8px;background:#333;display:none}#prog i{display:block;height:100%;background:#7db4ff;width:0}");
        sb.append("</style></head><body><header><h1>Control files</h1>");
        sb.append("<div class=\"dim\">").append(escape(file2.getAbsolutePath())).append("</div>");
        sb.append("<div class=\"bar\"><input type=\"search\" id=\"q\" placeholder=\"Search this folder\">");
        sb.append("<button onclick=\"mkdir()\">New folder</button>");
        sb.append("<label class=\"up\">Upload<input type=\"file\" id=\"up\" multiple hidden></label>");
        sb.append("</div><div id=\"prog\"><i></i></div><div id=\"st\" class=\"dim\"></div></header>");
        sb.append("<table><tr><th>Name</th><th>Size</th><th>Modified</th><th>Actions</th></tr>");
        File[] fileArrListFiles = file2.listFiles();
        ArrayList<File> arrayList = new ArrayList();
        if (fileArrListFiles != null) {
            Collections.addAll(arrayList, fileArrListFiles);
        }
        arrayList.sort(Comparator.comparing(new Function() { // from class: app.control.launcher.FileShareServer$$ExternalSyntheticLambda2
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return Boolean.valueOf(!((File) obj).isDirectory());
            }
        }).thenComparing(new Function() { // from class: app.control.launcher.FileShareServer$$ExternalSyntheticLambda3
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return ((File) obj).getName().toLowerCase(Locale.US);
            }
        }));
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US);
        for (File file3 : arrayList) {
            String strRelativePath2 = relativePath(file, file3);
            String str3 = str2 + encodePath(strRelativePath2);
            sb.append("<tr class=\"row\" data-name=\"").append(escape(file3.getName().toLowerCase(Locale.US))).append("\">");
            sb.append("<td>").append(file3.isDirectory() ? "📁 " : "📄 ").append("<a href=\"").append(str3).append("\">").append(escape(file3.getName())).append("</a></td>");
            sb.append("<td class=\"dim\">").append(file3.isDirectory() ? "—" : fmtBytes(file3.length())).append("</td>");
            sb.append("<td class=\"dim\">").append(simpleDateFormat.format(new Date(file3.lastModified()))).append("</td>");
            sb.append("<td class=\"acts\">");
            if (!file3.isDirectory()) {
                sb.append("<a href=\"").append(str3).append("\"><button>Download</button></a>");
            }
            sb.append("<button onclick=\"renameF(this)\" data-p=\"").append(escape(strRelativePath2)).append("\">Rename</button>");
            sb.append("<button onclick=\"moveF(this)\" data-p=\"").append(escape(strRelativePath2)).append("\">Move</button>");
            sb.append("<button onclick=\"copyF(this)\" data-p=\"").append(escape(strRelativePath2)).append("\">Copy</button>");
            sb.append("<button onclick=\"delF(this)\" data-p=\"").append(escape(strRelativePath2)).append("\">Delete</button>");
            sb.append("</td></tr>");
        }
        sb.append("</table><script>");
        sb.append("const DIR=\"").append(escape(strRelativePath)).append("\";");
        sb.append("const st=document.getElementById('st');");
        sb.append("async function act(op,fields){const b=new URLSearchParams({op,dir:DIR,...fields});");
        sb.append("const r=await fetch('/__action',{method:'POST',body:b});const j=await r.json();");
        sb.append("st.textContent=j.msg;if(j.ok)setTimeout(()=>location.reload(),400);}");
        sb.append("function mkdir(){const n=prompt('Folder name');if(n)act('mkdir',{name:n});}");
        sb.append("function renameF(b){const n=prompt('New name');if(n)act('rename',{path:b.dataset.p,name:n});}");
        sb.append("function moveF(b){const d=prompt('Move to folder (blank = top)','');if(d!==null)act('move',{path:b.dataset.p,dest:d});}");
        sb.append("function copyF(b){const d=prompt('Copy to folder (blank = top)','');if(d!==null)act('copy',{path:b.dataset.p,dest:d});}");
        sb.append("function delF(b){if(confirm('Delete this?'))act('delete',{path:b.dataset.p});}");
        sb.append("document.getElementById('q').addEventListener('input',e=>{const q=e.target.value.toLowerCase();");
        sb.append("document.querySelectorAll('.row').forEach(r=>r.style.display=r.dataset.name.includes(q)?'':'none');});");
        sb.append("document.getElementById('up').addEventListener('change',async e=>{");
        sb.append("const bar=document.querySelector('#prog i');document.getElementById('prog').style.display='block';");
        sb.append("for(const f of e.target.files){await new Promise(res=>{const x=new XMLHttpRequest();");
        sb.append("x.open('POST','/__upload?dir='+encodeURIComponent(DIR)+'&name='+encodeURIComponent(f.name));");
        sb.append("x.upload.onprogress=ev=>{if(ev.lengthComputable)bar.style.width=(100*ev.loaded/ev.total)+'%';};");
        sb.append("x.onload=()=>res();x.onerror=()=>res();x.send(f);});}");
        sb.append("location.reload();});");
        sb.append("</script></body></html>");
        return sb.toString();
    }

    private static String fmtBytes(long j) {
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < FileUtils.ONE_MB) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d));
        }
        return j < 1073741824 ? String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d)) : String.format(Locale.US, "%.2f GB", Double.valueOf(j / 1.073741824E9d));
    }

    private static String relativePath(File file, File file2) {
        try {
            if (!file.isDirectory()) {
                file = file.getParentFile();
            }
            String canonicalPath = file.getCanonicalPath();
            String canonicalPath2 = file2.getCanonicalPath();
            return canonicalPath2.equals(canonicalPath) ? "" : canonicalPath2.substring(canonicalPath.length() + 1).replace(File.separatorChar, IOUtils.DIR_SEPARATOR_UNIX);
        } catch (Exception e) {
            return file2.getName();
        }
    }

    private static String encodePath(String str) {
        StringBuilder sb = new StringBuilder();
        for (String str2 : str.split(SharePayload.PAGE_PATH)) {
            if (sb.length() > 0) {
                sb.append(IOUtils.DIR_SEPARATOR_UNIX);
            }
            try {
                sb.append(URLEncoder.encode(str2, StandardCharsets.UTF_8.name()).replace("+", "%20"));
            } catch (Exception e) {
                sb.append(str2);
            }
        }
        return sb.toString();
    }

    private static String escape(String str) {
        return str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    static long[] parseRange(String str, long j) {
        String strTrim;
        int iIndexOf;
        long jMin;
        if (str == null || j <= 0) {
            return null;
        }
        try {
            String lowerCase = str.trim().toLowerCase(Locale.US);
            if (!lowerCase.startsWith("bytes=") || (iIndexOf = (strTrim = lowerCase.substring(6).split(",")[0].trim()).indexOf(45)) < 0) {
                return null;
            }
            String strTrim2 = strTrim.substring(0, iIndexOf).trim();
            String strTrim3 = strTrim.substring(iIndexOf + 1).trim();
            long jMax = strTrim2.isEmpty() ? Math.max(0L, j - Long.parseLong(strTrim3)) : Long.parseLong(strTrim2);
            if (strTrim3.isEmpty() || strTrim2.isEmpty()) {
                jMin = j - 1;
            } else {
                jMin = Math.min(Long.parseLong(strTrim3), j - 1);
            }
            if (jMax >= 0 && jMax < j && jMin >= jMax) {
                return new long[]{jMax, jMin};
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    static String mime(String str) {
        String lowerCase = str.toLowerCase(Locale.US);
        if (lowerCase.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (lowerCase.endsWith(".txt") || lowerCase.endsWith(".md")) {
            return "text/plain; charset=utf-8";
        }
        if (lowerCase.endsWith(".jpg") || lowerCase.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lowerCase.endsWith(".png")) {
            return ImageShareProvider.PNG_MIME;
        }
        if (lowerCase.endsWith(".gif")) {
            return "image/gif";
        }
        if (lowerCase.endsWith(".mp4")) {
            return "video/mp4";
        }
        if (lowerCase.endsWith(".mp3")) {
            return "audio/mpeg";
        }
        if (lowerCase.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (lowerCase.endsWith(".apk")) {
            return SharePayload.APK_MIME;
        }
        return lowerCase.endsWith(".zip") ? "application/zip" : "application/octet-stream";
    }
}
