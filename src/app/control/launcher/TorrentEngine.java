/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Environment;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.CharEncoding;
import org.json.JSONArray;
import org.json.JSONObject;

final class TorrentEngine {
    static final int BLOCK = 16384;
    private static final String[] DHT_BOOTSTRAP = {"router.bittorrent.com:6881", "router.utorrent.com:6881", "dht.transmissionbt.com:6881", "dht.libtorrent.org:25401"};
    static final int LISTEN_PORT = 6881;
    private static TorrentEngine instance;
    private final Context ctx;
    private Listener listener;
    private ServerSocket listenerSocket;
    final List<Torrent> torrents = new CopyOnWriteArrayList();
    private final byte[] peerId = new byte[20];
    private final byte[] dhtId = new byte[20];
    private volatile boolean listenerStarted = false;
    private int dhtTx = 1;

    interface Listener {
        void onChanged();
    }

    static final class FileEntry {
        long length;
        long offset;
        String path;

        FileEntry() {
        }
    }

    static final class Torrent {
        byte[] infoHash;
        String magnet;
        String name = "";
        final List<String> trackers = new ArrayList();
        long totalSize = -1;
        int pieceLength = 0;
        byte[] pieceHashes = new byte[0];
        final List<FileEntry> files = new ArrayList();
        boolean[] have = new boolean[0];
        volatile String state = "queued";
        volatile String error = "";
        volatile long downloaded = 0;
        volatile long uploaded = 0;
        volatile int peerCount = 0;
        volatile long speedBps = 0;
        volatile boolean running = false;
        final Map<Integer, byte[]> partial = new ConcurrentHashMap();
        final Map<Integer, boolean[]> partialBlocks = new ConcurrentHashMap();
        final Set<String> knownPeers = Collections.synchronizedSet(new HashSet());
        final List<PeerConn> peers = new CopyOnWriteArrayList();
        long lastSpeedBytes = 0;
        long lastSpeedAt = 0;

        Torrent() {
        }

        int pieceCount() {
            return this.have.length;
        }

        long pieceSize(int i) {
            return i < pieceCount() + (-1) ? this.pieceLength : this.totalSize - (((long) this.pieceLength) * ((long) (pieceCount() - 1)));
        }

        int haveCount() {
            int i = 0;
            for (boolean z : this.have) {
                if (z) {
                    i++;
                }
            }
            return i;
        }

        double progress() {
            if (this.totalSize > 0) {
                return Math.min(1.0d, this.downloaded / this.totalSize);
            }
            return 0.0d;
        }

        boolean complete() {
            return pieceCount() > 0 && haveCount() == pieceCount();
        }
    }

    static synchronized TorrentEngine get(Context context) {
        if (instance == null) {
            instance = new TorrentEngine(context.getApplicationContext());
        }
        return instance;
    }

    private TorrentEngine(Context context) {
        this.ctx = context;
        SecureRandom secureRandom = new SecureRandom();
        byte[] bArr = new byte[12];
        secureRandom.nextBytes(bArr);
        System.arraycopy("-CT2070-".getBytes(StandardCharsets.US_ASCII), 0, this.peerId, 0, 8);
        System.arraycopy(bArr, 0, this.peerId, 8, 12);
        secureRandom.nextBytes(this.dhtId);
        load();
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    private void changed() {
        save();
        Listener listener = this.listener;
        if (listener != null) {
            listener.onChanged();
        }
    }

    File downloadRoot() {
        File externalFilesDir = this.ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (externalFilesDir == null) {
            externalFilesDir = this.ctx.getFilesDir();
        }
        File file = new File(externalFilesDir, "Control Torrents");
        file.mkdirs();
        return file;
    }

    static byte[] parseInfoHash(String str) {
        try {
            String strTrim = str.trim();
            int iIndexOf = strTrim.toLowerCase().indexOf("xt=urn:btih:");
            if (iIndexOf < 0) {
                return null;
            }
            String strSubstring = strTrim.substring(iIndexOf + 12);
            int iIndexOf2 = strSubstring.indexOf(38);
            if (iIndexOf2 >= 0) {
                strSubstring = strSubstring.substring(0, iIndexOf2);
            }
            String strTrim2 = URLDecoder.decode(strSubstring, CharEncoding.UTF_8).trim();
            if (strTrim2.length() == 40) {
                return hexToBytes(strTrim2);
            }
            if (strTrim2.length() == 32) {
                return base32ToBytes(strTrim2.toUpperCase());
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    Torrent addMagnet(String str) {
        byte[] infoHash = parseInfoHash(str);
        if (infoHash == null) {
            return null;
        }
        for (Torrent torrent : this.torrents) {
            if (Arrays.equals(torrent.infoHash, infoHash)) {
                return torrent;
            }
        }
        Torrent torrent2 = new Torrent();
        torrent2.magnet = str.trim();
        torrent2.infoHash = infoHash;
        try {
            for (String str2 : str.split("&")) {
                if (str2.startsWith("dn=")) {
                    torrent2.name = URLDecoder.decode(str2.substring(3), CharEncoding.UTF_8);
                }
                if (str2.startsWith("tr=")) {
                    torrent2.trackers.add(URLDecoder.decode(str2.substring(3), CharEncoding.UTF_8));
                }
            }
        } catch (Exception e) {
        }
        if (torrent2.name.isEmpty()) {
            torrent2.name = bytesToHex(infoHash).substring(0, 12);
        }
        this.torrents.add(torrent2);
        changed();
        start(torrent2);
        return torrent2;
    }

    Torrent addTorrentFile(byte[] bArr) {
        try {
            byte[] bArrInfoBytes = Bencode.infoBytes(bArr);
            Torrent torrentAddMagnet = addMagnet("magnet:?xt=urn:btih:" + bytesToHex(MessageDigest.getInstance("SHA-1").digest(bArrInfoBytes)));
            if (torrentAddMagnet != null) {
                applyMetadata(torrentAddMagnet, bArrInfoBytes);
            }
            return torrentAddMagnet;
        } catch (Exception e) {
            return null;
        }
    }

    void start(final Torrent torrent) {
        if (torrent.running) {
            return;
        }
        torrent.running = true;
        torrent.state = torrent.pieceCount() > 0 ? "downloading" : "metadata";
        torrent.error = "";
        ensureListener();
        TorrentService.start(this.ctx);
        new Thread(new Runnable() { // from class: app.control.launcher.TorrentEngine$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                TorrentEngine.this.lambda$start$0(torrent);
            }
        }, "torrent-" + bytesToHex(torrent.infoHash).substring(0, 6)).start();
        changed();
    }

    void pause(Torrent torrent) {
        torrent.running = false;
        torrent.state = "paused";
        Iterator<PeerConn> it = torrent.peers.iterator();
        while (it.hasNext()) {
            it.next().close();
        }
        changed();
    }

    void remove(Torrent torrent, boolean z) {
        pause(torrent);
        this.torrents.remove(torrent);
        if (z) {
            deleteTree(new File(downloadRoot(), safeName(torrent.name)));
        }
        changed();
    }

    boolean anyActive() {
        Iterator<Torrent> it = this.torrents.iterator();
        while (it.hasNext()) {
            if (it.next().running) {
                return true;
            }
        }
        return false;
    }

    private void deleteTree(File file) {
        File[] fileArrListFiles;
        if (file.isDirectory() && (fileArrListFiles = file.listFiles()) != null) {
            for (File file2 : fileArrListFiles) {
                deleteTree(file2);
            }
        }
        file.delete();
    }

    static String safeName(String str) {
        String strTrim = str.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return (strTrim.isEmpty() || strTrim.equals(".") || strTrim.equals("..")) ? "torrent" : strTrim;
    }

    synchronized boolean applyMetadata(Torrent torrent, byte[] bArr) {
        long j;
        try {
            if (!Arrays.equals(MessageDigest.getInstance("SHA-1").digest(bArr), torrent.infoHash)) {
                return false;
            }
            Map<String, Object> mapAsDict = Bencode.asDict(Bencode.parse(bArr));
            if (mapAsDict == null) {
                return false;
            }
            String strAsString = Bencode.asString(mapAsDict.get(FinderChrome.SORT_NAME));
            if (strAsString != null && !strAsString.isEmpty()) {
                torrent.name = strAsString;
            }
            torrent.pieceLength = (int) Bencode.asLong(mapAsDict.get("piece length"), 0L);
            torrent.pieceHashes = Bencode.asBytes(mapAsDict.get("pieces"));
            if (torrent.pieceLength > 0 && torrent.pieceHashes != null) {
                torrent.files.clear();
                List<Object> listAsList = Bencode.asList(mapAsDict.get(AppInspectorActivity.MODE_FILES));
                if (listAsList != null) {
                    Iterator<Object> it = listAsList.iterator();
                    j = 0;
                    while (it.hasNext()) {
                        Map<String, Object> mapAsDict2 = Bencode.asDict(it.next());
                        if (mapAsDict2 != null) {
                            FileEntry fileEntry = new FileEntry();
                            fileEntry.length = Bencode.asLong(mapAsDict2.get("length"), 0L);
                            StringBuilder sb = new StringBuilder(safeName(torrent.name));
                            List<Object> listAsList2 = Bencode.asList(mapAsDict2.get("path"));
                            if (listAsList2 != null) {
                                Iterator<Object> it2 = listAsList2.iterator();
                                while (it2.hasNext()) {
                                    String strAsString2 = Bencode.asString(it2.next());
                                    if (strAsString2 != null) {
                                        sb.append(IOUtils.DIR_SEPARATOR_UNIX).append(safeName(strAsString2));
                                    }
                                }
                            }
                            fileEntry.path = sb.toString();
                            fileEntry.offset = j;
                            j += fileEntry.length;
                            torrent.files.add(fileEntry);
                        }
                    }
                } else {
                    FileEntry fileEntry2 = new FileEntry();
                    fileEntry2.length = Bencode.asLong(mapAsDict.get("length"), 0L);
                    fileEntry2.path = safeName(torrent.name);
                    fileEntry2.offset = 0L;
                    j = fileEntry2.length;
                    torrent.files.add(fileEntry2);
                }
                torrent.totalSize = j;
                int length = torrent.pieceHashes.length / 20;
                if (torrent.have.length != length) {
                    boolean[] zArr = torrent.have;
                    torrent.have = new boolean[length];
                    System.arraycopy(zArr, 0, torrent.have, 0, Math.min(zArr.length, length));
                }
                recomputeDownloaded(torrent);
                if (torrent.state.equals("metadata")) {
                    torrent.state = "downloading";
                }
                changed();
                return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private void recomputeDownloaded(Torrent torrent) {
        long jPieceSize = 0;
        for (int i = 0; i < torrent.pieceCount(); i++) {
            if (torrent.have[i]) {
                jPieceSize += torrent.pieceSize(i);
            }
        }
        torrent.downloaded = jPieceSize;
    }

    private File storeFile() {
        return new File(this.ctx.getFilesDir(), "torrents.json");
    }

    private synchronized void save() {
        try {
            JSONArray jSONArray = new JSONArray();
            for (Torrent torrent : this.torrents) {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("magnet", torrent.magnet);
                jSONObject.put(FinderChrome.SORT_NAME, torrent.name);
                jSONObject.put("state", torrent.state);
                if (torrent.pieceCount() > 0) {
                    byte[] bArr = new byte[(torrent.pieceCount() + 7) / 8];
                    for (int i = 0; i < torrent.pieceCount(); i++) {
                        if (torrent.have[i]) {
                            int i2 = i / 8;
                            bArr[i2] = (byte) (bArr[i2] | ((byte) (1 << (7 - (i % 8)))));
                        }
                    }
                    jSONObject.put("bitfield", Base64.getEncoder().encodeToString(bArr));
                    jSONObject.put("pieceLength", torrent.pieceLength);
                    jSONObject.put("totalSize", torrent.totalSize);
                    jSONObject.put("pieces", Base64.getEncoder().encodeToString(torrent.pieceHashes));
                    JSONArray jSONArray2 = new JSONArray();
                    for (FileEntry fileEntry : torrent.files) {
                        JSONObject jSONObject2 = new JSONObject();
                        jSONObject2.put("path", fileEntry.path);
                        jSONObject2.put("length", fileEntry.length);
                        jSONObject2.put("offset", fileEntry.offset);
                        jSONArray2.put(jSONObject2);
                    }
                    jSONObject.put(AppInspectorActivity.MODE_FILES, jSONArray2);
                }
                jSONArray.put(jSONObject);
            }
            JSONObject jSONObject3 = new JSONObject();
            jSONObject3.put("torrents", jSONArray);
            FileWriter fileWriter = new FileWriter(storeFile());
            try {
                fileWriter.write(jSONObject3.toString());
                fileWriter.close();
            } catch (Throwable th) {
                try {
                    fileWriter.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
        }
    }

    private void load() {
        JSONArray jSONArrayOptJSONArray;
        try {
            File fileStoreFile = storeFile();
            if (fileStoreFile.exists() && (jSONArrayOptJSONArray = new JSONObject(new String(Files.readAllBytes(fileStoreFile.toPath()), StandardCharsets.UTF_8)).optJSONArray("torrents")) != null) {
                for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                    JSONObject jSONObject = jSONArrayOptJSONArray.getJSONObject(i);
                    Torrent torrent = new Torrent();
                    torrent.magnet = jSONObject.optString("magnet", "");
                    torrent.infoHash = parseInfoHash(torrent.magnet);
                    if (torrent.infoHash != null) {
                        torrent.name = jSONObject.optString(FinderChrome.SORT_NAME, "");
                        try {
                            for (String str : torrent.magnet.split("&")) {
                                if (str.startsWith("tr=")) {
                                    torrent.trackers.add(URLDecoder.decode(str.substring(3), CharEncoding.UTF_8));
                                }
                            }
                        } catch (Exception e) {
                        }
                        torrent.pieceLength = jSONObject.optInt("pieceLength", 0);
                        torrent.totalSize = jSONObject.optLong("totalSize", -1L);
                        String strOptString = jSONObject.optString("pieces", "");
                        if (!strOptString.isEmpty()) {
                            torrent.pieceHashes = Base64.getDecoder().decode(strOptString);
                        }
                        JSONArray jSONArrayOptJSONArray2 = jSONObject.optJSONArray(AppInspectorActivity.MODE_FILES);
                        if (jSONArrayOptJSONArray2 != null) {
                            for (int i2 = 0; i2 < jSONArrayOptJSONArray2.length(); i2++) {
                                JSONObject jSONObject2 = jSONArrayOptJSONArray2.getJSONObject(i2);
                                FileEntry fileEntry = new FileEntry();
                                fileEntry.path = jSONObject2.optString("path", "");
                                fileEntry.length = jSONObject2.optLong("length", 0L);
                                fileEntry.offset = jSONObject2.optLong("offset", 0L);
                                torrent.files.add(fileEntry);
                            }
                        }
                        int length = torrent.pieceHashes.length / 20;
                        torrent.have = new boolean[length];
                        String strOptString2 = jSONObject.optString("bitfield", "");
                        if (!strOptString2.isEmpty()) {
                            byte[] bArrDecode = Base64.getDecoder().decode(strOptString2);
                            for (int i3 = 0; i3 < length && i3 / 8 < bArrDecode.length; i3++) {
                                boolean[] zArr = torrent.have;
                                boolean z = true;
                                if ((bArrDecode[i3 / 8] & (1 << (7 - (i3 % 8)))) == 0) {
                                    z = false;
                                }
                                zArr[i3] = z;
                            }
                        }
                        recomputeDownloaded(torrent);
                        torrent.state = "paused";
                        this.torrents.add(torrent);
                    }
                }
            }
        } catch (Exception e2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: runTorrent, reason: merged with bridge method [inline-methods] */
    public void lambda$start$0(Torrent torrent) {
        ArrayList<String> arrayList;
        boolean z;
        long j = 0;
        while (torrent.running) {
            try { // M2: jadx duplicated outer try/catch(Interrupted) removed
                    long jCurrentTimeMillis = System.currentTimeMillis();
                    if (jCurrentTimeMillis - j > 45000 || torrent.peers.isEmpty()) {
                        try {
                            discoverPeers(torrent);
                            j = jCurrentTimeMillis;
                        } catch (Exception e) {
                            j = jCurrentTimeMillis;
                        }
                    }
                    synchronized (torrent.knownPeers) {
                        try {
                            arrayList = new ArrayList(torrent.knownPeers);
                        } catch (Throwable th) {
                            throw th;
                        }
                    }
                    for (String str : arrayList) {
                        if (!torrent.running || torrent.peers.size() >= 14) {
                            break; // M2: jadx duplicated break removed
                        }
                        Iterator<PeerConn> it = torrent.peers.iterator();
                        while (true) {
                            if (it.hasNext()) {
                                if (it.next().addr.equals(str)) {
                                    z = true;
                                    break;
                                }
                            } else {
                                z = false;
                                break;
                            }
                        }
                        if (!z) {
                            final String[] strArrSplit = str.split(":");
                            if (strArrSplit.length == 2) {
                                final PeerConn peerConn = new PeerConn(torrent, str);
                                torrent.peers.add(peerConn);
                                new Thread(new Runnable() { // from class: app.control.launcher.TorrentEngine$$ExternalSyntheticLambda2
                                    @Override // java.lang.Runnable
                                    public final void run() {
                                        TorrentEngine.PeerConn peerConn2 = peerConn;
                                        String[] strArr = strArrSplit;
                                        peerConn2.connect(strArr[0], Integer.parseInt(strArr[1]));
                                    }
                                }, "peer").start();
                            }
                        }
                    }
                    torrent.peerCount = torrent.peers.size();
                    if (torrent.complete() && torrent.state.equals("downloading")) {
                        torrent.state = "seeding";
                        changed();
                    }
                    if (jCurrentTimeMillis - torrent.lastSpeedAt >= CamProxy.ANNOUNCE_INTERVAL_MS) {
                        torrent.speedBps = ((torrent.downloaded - torrent.lastSpeedBytes) * 1000) / Math.max(1L, jCurrentTimeMillis - torrent.lastSpeedAt);
                        torrent.lastSpeedBytes = torrent.downloaded;
                        torrent.lastSpeedAt = jCurrentTimeMillis;
                        Listener listener = this.listener;
                        if (listener != null) {
                            listener.onChanged();
                        }
                    }
                    Thread.sleep(1500L);
            } catch (Exception e2) {
                // sleep interrupt lands here; loop re-checks torrent.running
            }
        }
        torrent.peerCount = 0;
        torrent.speedBps = 0L;
        if (!anyActive()) {
            TorrentService.stop(this.ctx);
        }
        changed();
    }

    private void discoverPeers(Torrent torrent) {
        for (String str : torrent.trackers) {
            try {
                if (str.startsWith("udp://")) {
                    udpTracker(torrent, str);
                } else if (str.startsWith("http")) {
                    httpTracker(torrent, str);
                }
            } catch (Exception e) {
            }
        }
        try {
            dhtFindPeers(torrent);
        } catch (Exception e2) {
        }
    }

    private void addPeersCompact(Torrent torrent, byte[] bArr) {
        if (bArr == null) {
            return;
        }
        int i = 0;
        while (true) {
            int i2 = i + 6;
            if (i2 <= bArr.length) {
                String str = (bArr[i] & 255) + "." + (bArr[i + 1] & 255) + "." + (bArr[i + 2] & 255) + "." + (bArr[i + 3] & 255);
                int i3 = (bArr[i + 5] & 255) | ((bArr[i + 4] & 255) << 8);
                if (i3 > 0) {
                    torrent.knownPeers.add(str + ":" + i3);
                }
                i = i2;
            } else {
                return;
            }
        }
    }

    private String percentEncode(byte[] bArr) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bArr) {
            int i = b & 255;
            if ((i >= 65 && i <= 90) || ((i >= 97 && i <= 122) || ((i >= 48 && i <= 57) || i == 45 || i == 95 || i == 46 || i == 126))) {
                sb.append((char) i);
            } else {
                sb.append(String.format("%%%02X", Integer.valueOf(i)));
            }
        }
        return sb.toString();
    }

    private void httpTracker(Torrent torrent, String str) throws Exception {
        long jMax = torrent.totalSize > 0 ? Math.max(0L, torrent.totalSize - torrent.downloaded) : 0L;
        String str2 = str.contains("?") ? "&" : "?";
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str + str2 + "info_hash=" + percentEncode(torrent.infoHash) + "&peer_id=" + percentEncode(this.peerId) + "&port=6881&uploaded=" + torrent.uploaded + "&downloaded=" + torrent.downloaded + "&left=" + jMax + "&compact=1&numwant=50&event=started").openConnection();
        httpURLConnection.setConnectTimeout(8000);
        httpURLConnection.setReadTimeout(8000);
        httpURLConnection.setRequestProperty("User-Agent", "Control/2.07");
        InputStream inputStream = httpURLConnection.getInputStream();
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[8192];
            while (true) {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    break;
                } else {
                    byteArrayOutputStream.write(bArr, 0, i);
                }
            }
            Map<String, Object> mapAsDict = Bencode.asDict(Bencode.parse(byteArrayOutputStream.toByteArray()));
            if (mapAsDict != null) {
                Object obj = mapAsDict.get("peers");
                if (obj instanceof byte[]) {
                    addPeersCompact(torrent, (byte[]) obj);
                }
                List<Object> listAsList = Bencode.asList(obj);
                if (listAsList != null) {
                    Iterator<Object> it = listAsList.iterator();
                    while (it.hasNext()) {
                        Map<String, Object> mapAsDict2 = Bencode.asDict(it.next());
                        if (mapAsDict2 != null) {
                            String strAsString = Bencode.asString(mapAsDict2.get("ip"));
                            long jAsLong = Bencode.asLong(mapAsDict2.get("port"), 0L);
                            if (strAsString != null && jAsLong > 0) {
                                torrent.knownPeers.add(strAsString + ":" + jAsLong);
                            }
                        }
                    }
                }
                if (inputStream != null) {
                    inputStream.close();
                    return;
                }
                return;
            }
            if (inputStream != null) {
                inputStream.close();
            }
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    private void udpTracker(Torrent torrent, String str) throws Exception {
        String strSubstring = str.substring(6);
        int iIndexOf = strSubstring.indexOf(47);
        if (iIndexOf >= 0) {
            strSubstring = strSubstring.substring(0, iIndexOf);
        }
        String[] strArrSplit = strSubstring.split(":");
        String str2 = strArrSplit[0];
        int i = strArrSplit.length > 1 ? Integer.parseInt(strArrSplit[1]) : 80;
        InetAddress byName = InetAddress.getByName(str2);
        DatagramSocket datagramSocket = new DatagramSocket();
        try {
            datagramSocket.setSoTimeout(8000);
            SecureRandom secureRandom = new SecureRandom();
            int iNextInt = secureRandom.nextInt();
            ByteBuffer byteBufferAllocate = ByteBuffer.allocate(16);
            byteBufferAllocate.putLong(4497486125440L);
            byteBufferAllocate.putInt(0);
            byteBufferAllocate.putInt(iNextInt);
            datagramSocket.send(new DatagramPacket(byteBufferAllocate.array(), 16, byName, i));
            byte[] bArr = new byte[2048];
            DatagramPacket datagramPacket = new DatagramPacket(bArr, 2048);
            datagramSocket.receive(datagramPacket);
            ByteBuffer byteBufferWrap = ByteBuffer.wrap(bArr, 0, datagramPacket.getLength());
            if (byteBufferWrap.getInt() == 0 && byteBufferWrap.getInt() == iNextInt) {
                long j = byteBufferWrap.getLong();
                int iNextInt2 = secureRandom.nextInt();
                ByteBuffer byteBufferAllocate2 = ByteBuffer.allocate(98);
                byteBufferAllocate2.putLong(j);
                byteBufferAllocate2.putInt(1);
                byteBufferAllocate2.putInt(iNextInt2);
                byteBufferAllocate2.put(torrent.infoHash);
                byteBufferAllocate2.put(this.peerId);
                byteBufferAllocate2.putLong(torrent.downloaded);
                long jMax = 0;
                if (torrent.totalSize > 0) {
                    jMax = Math.max(0L, torrent.totalSize - torrent.downloaded);
                }
                byteBufferAllocate2.putLong(jMax);
                byteBufferAllocate2.putLong(torrent.uploaded);
                byteBufferAllocate2.putInt(2);
                byteBufferAllocate2.putInt(0);
                byteBufferAllocate2.putInt(secureRandom.nextInt());
                byteBufferAllocate2.putInt(50);
                byteBufferAllocate2.putShort((short) 6881);
                datagramSocket.send(new DatagramPacket(byteBufferAllocate2.array(), 98, byName, i));
                DatagramPacket datagramPacket2 = new DatagramPacket(bArr, 2048);
                datagramSocket.receive(datagramPacket2);
                ByteBuffer byteBufferWrap2 = ByteBuffer.wrap(bArr, 0, datagramPacket2.getLength());
                if (byteBufferWrap2.getInt() == 1 && byteBufferWrap2.getInt() == iNextInt2) {
                    byteBufferWrap2.getInt();
                    byteBufferWrap2.getInt();
                    byteBufferWrap2.getInt();
                    byte[] bArr2 = new byte[byteBufferWrap2.remaining()];
                    byteBufferWrap2.get(bArr2);
                    addPeersCompact(torrent, bArr2);
                    datagramSocket.close();
                    return;
                }
                datagramSocket.close();
                return;
            }
            datagramSocket.close();
        } catch (Throwable th) {
            try {
                datagramSocket.close();
                throw th;
            } catch (Throwable th2) {
                th.addSuppressed(th2);
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class DhtNode {
        byte[] id;
        String ip;
        int port;

        DhtNode(byte[] bArr, String str, int i) {
            this.id = bArr;
            this.ip = str;
            this.port = i;
        }
    }

    private Map<String, Object> dhtQuery(DatagramSocket datagramSocket, String str, int i, String str2, Map<String, Object> map) {
        try {
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            int i2 = this.dhtTx;
            this.dhtTx = i2 + 1;
            linkedHashMap.put("t", new byte[]{(byte) (i2 & 255), (byte) ((this.dhtTx >> 8) & 255)});
            linkedHashMap.put("y", "q");
            linkedHashMap.put("q", str2);
            linkedHashMap.put("a", map);
            byte[] bArrEncode = Bencode.encode(linkedHashMap);
            datagramSocket.send(new DatagramPacket(bArrEncode, bArrEncode.length, InetAddress.getByName(str), i));
            byte[] bArr = new byte[8192];
            DatagramPacket datagramPacket = new DatagramPacket(bArr, 8192);
            datagramSocket.receive(datagramPacket);
            Map<String, Object> mapAsDict = Bencode.asDict(Bencode.parse(Arrays.copyOf(bArr, datagramPacket.getLength())));
            if (mapAsDict == null) {
                return null;
            }
            return Bencode.asDict(mapAsDict.get("r"));
        } catch (Exception e) {
            return null;
        }
    }

    private List<DhtNode> parseNodes(byte[] bArr) {
        ArrayList arrayList = new ArrayList();
        if (bArr == null) {
            return arrayList;
        }
        int i = 0;
        while (true) {
            int i2 = i + 26;
            if (i2 <= bArr.length) {
                int i3 = i + 20;
                byte[] bArrCopyOfRange = Arrays.copyOfRange(bArr, i, i3);
                String str = (bArr[i3] & 255) + "." + (bArr[i + 21] & 255) + "." + (bArr[i + 22] & 255) + "." + (bArr[i + 23] & 255);
                int i4 = (bArr[i + 25] & 255) | ((bArr[i + 24] & 255) << 8);
                if (i4 > 0) {
                    arrayList.add(new DhtNode(bArrCopyOfRange, str, i4));
                }
                i = i2;
            } else {
                return arrayList;
            }
        }
    }

    private void dhtFindPeers(final Torrent torrent) {
        String str;
        String str2;
        char c;
        Iterator<Object> it;
        HashSet hashSet;
        try {
            DatagramSocket datagramSocket = new DatagramSocket();
            try {
                datagramSocket.setSoTimeout(2500);
                ArrayList arrayList = new ArrayList();
                String[] strArr = DHT_BOOTSTRAP;
                int length = strArr.length;
                int i = 0;
                int i2 = 0;
                while (true) {
                    str = "id";
                    str2 = ":";
                    if (i2 >= length) {
                        break;
                    }
                    String[] strArrSplit = strArr[i2].split(":");
                    LinkedHashMap linkedHashMap = new LinkedHashMap();
                    linkedHashMap.put("id", this.dhtId);
                    linkedHashMap.put("target", this.dhtId);
                    Map<String, Object> mapDhtQuery = dhtQuery(datagramSocket, strArrSplit[0], Integer.parseInt(strArrSplit[1]), "find_node", linkedHashMap);
                    if (mapDhtQuery != null) {
                        arrayList.addAll(parseNodes(Bencode.asBytes(mapDhtQuery.get("nodes"))));
                    }
                    i2++;
                }
                HashSet hashSet2 = new HashSet();
                int i3 = 0;
                while (i3 < 3 && !arrayList.isEmpty()) {
                    arrayList.sort(new Comparator() { // from class: app.control.launcher.TorrentEngine$$ExternalSyntheticLambda1
                        @Override // java.util.Comparator
                        public final int compare(Object obj, Object obj2) {
                            return TorrentEngine.this.lambda$dhtFindPeers$2(torrent, (TorrentEngine.DhtNode) obj, (TorrentEngine.DhtNode) obj2);
                        }
                    });
                    ArrayList arrayList2 = new ArrayList();
                    Iterator it2 = arrayList.iterator();
                    int i4 = i;
                    while (it2.hasNext()) {
                        DhtNode dhtNode = (DhtNode) it2.next();
                        String str3 = dhtNode.ip + str2 + dhtNode.port;
                        if (hashSet2.contains(str3) || i4 >= 8) {
                            c = 3;
                            str2 = str2;
                            arrayList2 = arrayList2;
                        } else {
                            hashSet2.add(str3);
                            int i5 = i4 + 1;
                            LinkedHashMap linkedHashMap2 = new LinkedHashMap();
                            linkedHashMap2.put(str, this.dhtId);
                            linkedHashMap2.put("info_hash", torrent.infoHash);
                            ArrayList arrayList3 = arrayList2;
                            it2 = it2;
                            String str4 = str2;
                            str = str;
                            Map<String, Object> mapDhtQuery2 = dhtQuery(datagramSocket, dhtNode.ip, dhtNode.port, "get_peers", linkedHashMap2);
                            if (mapDhtQuery2 == null) {
                                hashSet2 = hashSet2;
                                c = 3;
                            } else {
                                List<Object> listAsList = Bencode.asList(mapDhtQuery2.get("values"));
                                if (listAsList != null) {
                                    Iterator<Object> it3 = listAsList.iterator();
                                    while (it3.hasNext()) {
                                        byte[] bArrAsBytes = Bencode.asBytes(it3.next());
                                        if (bArrAsBytes == null || bArrAsBytes.length != 6) {
                                            it = it3;
                                            hashSet = hashSet2;
                                        } else {
                                            it = it3;
                                            hashSet = hashSet2;
                                            String str5 = (bArrAsBytes[0] & 255) + "." + (bArrAsBytes[1] & 255) + "." + (bArrAsBytes[2] & 255) + "." + (bArrAsBytes[3] & 255);
                                            int i6 = (bArrAsBytes[5] & 255) | ((bArrAsBytes[4] & 255) << 8);
                                            if (i6 > 0) {
                                                torrent.knownPeers.add(str5 + str4 + i6);
                                            }
                                        }
                                        it3 = it;
                                        hashSet2 = hashSet;
                                    }
                                }
                                hashSet2 = hashSet2;
                                c = 3;
                                arrayList3.addAll(parseNodes(Bencode.asBytes(mapDhtQuery2.get("nodes"))));
                            }
                            str2 = str4;
                            arrayList2 = arrayList3;
                            i4 = i5;
                        }
                        str = str;
                        it2 = it2;
                        hashSet2 = hashSet2;
                    }
                    i3++;
                    arrayList = arrayList2;
                    i = 0;
                }
                datagramSocket.close();
            } catch (Throwable th) {
                try {
                    datagramSocket.close();
                    throw th;
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                    throw th;
                }
            }
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$dhtFindPeers$2(Torrent torrent, DhtNode dhtNode, DhtNode dhtNode2) {
        return compareDistance(dhtNode.id, dhtNode2.id, torrent.infoHash);
    }

    private int compareDistance(byte[] bArr, byte[] bArr2, byte[] bArr3) {
        for (int i = 0; i < 20; i++) {
            int i2 = (bArr[i] ^ bArr3[i]) & 255;
            int i3 = (bArr2[i] ^ bArr3[i]) & 255;
            if (i2 != i3) {
                return Integer.compare(i2, i3);
            }
        }
        return 0;
    }

    private File fileFor(Torrent torrent, FileEntry fileEntry) {
        File fileDownloadRoot = downloadRoot();
        File file = new File(fileDownloadRoot, fileEntry.path);
        try {
            if (!file.getCanonicalPath().startsWith(fileDownloadRoot.getCanonicalPath())) {
                return new File(fileDownloadRoot, safeName(fileEntry.path));
            }
        } catch (Exception e) {
        }
        return file;
    }

    synchronized void writePiece(Torrent torrent, int i, byte[] bArr) throws Exception {
        long j = ((long) i) * ((long) torrent.pieceLength);
        int i2 = 0;
        for (FileEntry fileEntry : torrent.files) {
            long j2 = fileEntry.offset;
            long j3 = fileEntry.offset + fileEntry.length;
            long length = ((long) bArr.length) + j;
            long jMax = Math.max(j, j2);
            long jMin = Math.min(length, j3);
            if (jMin > jMax) {
                File fileFileFor = fileFor(torrent, fileEntry);
                File parentFile = fileFileFor.getParentFile();
                if (parentFile != null) {
                    parentFile.mkdirs();
                }
                RandomAccessFile randomAccessFile = new RandomAccessFile(fileFileFor, "rw");
                try {
                    randomAccessFile.seek(jMax - j2);
                    int i3 = (int) (jMin - jMax);
                    randomAccessFile.write(bArr, (int) (jMax - j), i3);
                    randomAccessFile.close();
                    i2 += i3;
                } catch (Throwable th) {
                    try {
                        randomAccessFile.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            }
        }
        if (i2 == 0) {
            throw new Exception("piece maps to no file");
        }
    }

    synchronized byte[] readBlock(Torrent torrent, int i, int i2, int i3) {
        try {
            long j = (((long) i) * ((long) torrent.pieceLength)) + ((long) i2);
            byte[] bArr = new byte[i3];
            int i4 = 0;
            for (FileEntry fileEntry : torrent.files) {
                long j2 = fileEntry.offset;
                long j3 = fileEntry.offset + fileEntry.length;
                long jMax = Math.max(j, j2);
                byte[] bArr2 = bArr;
                long jMin = Math.min(((long) i3) + j, j3);
                if (jMin <= jMax) {
                    bArr = bArr2;
                } else {
                    File fileFileFor = fileFor(torrent, fileEntry);
                    if (!fileFileFor.exists()) {
                        return null;
                    }
                    RandomAccessFile randomAccessFile = new RandomAccessFile(fileFileFor, "r");
                    try {
                        randomAccessFile.seek(jMax - j2);
                        bArr = bArr2;
                        int i5 = randomAccessFile.read(bArr, (int) (jMax - j), (int) (jMin - jMax));
                        if (i5 > 0) {
                            i4 += i5;
                        }
                        randomAccessFile.close();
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
            }
            return i4 == i3 ? bArr : null;
        } catch (Exception e) {
            return null;
        }
    }

    synchronized boolean verifyAndStore(Torrent torrent, int i, byte[] bArr) {
        try {
            int i2 = i * 20;
            if (!Arrays.equals(MessageDigest.getInstance("SHA-1").digest(bArr), Arrays.copyOfRange(torrent.pieceHashes, i2, i2 + 20))) {
                return false;
            }
            writePiece(torrent, i, bArr);
            torrent.have[i] = true;
            recomputeDownloaded(torrent);
            Iterator<PeerConn> it = torrent.peers.iterator();
            while (it.hasNext()) {
                it.next().sendHave(i);
            }
            changed();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void ensureListener() {
        if (this.listenerStarted) {
            return;
        }
        this.listenerStarted = true;
        new Thread(new Runnable() { // from class: app.control.launcher.TorrentEngine$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                TorrentEngine.this.lambda$ensureListener$4();
            }
        }, "torrent-listen").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensureListener$4() {
        try {
            this.listenerSocket = new ServerSocket(LISTEN_PORT);
            while (true) {
                final Socket socketAccept = this.listenerSocket.accept();
                new Thread(new Runnable() { // from class: app.control.launcher.TorrentEngine$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        TorrentEngine.this.lambda$ensureListener$3(socketAccept);
                    }
                }, "peer-in").start();
            }
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: acceptPeer, reason: merged with bridge method [inline-methods] */
    public void lambda$ensureListener$3(Socket socket) {
        try {
            socket.setSoTimeout(30000);
            byte[] bArr = new byte[68];
            new DataInputStream(socket.getInputStream()).readFully(bArr);
            if (bArr[0] != 19) {
                socket.close();
                return;
            }
            byte[] bArrCopyOfRange = Arrays.copyOfRange(bArr, 28, 48);
            Torrent torrent = null;
            for (Torrent torrent2 : this.torrents) {
                if (torrent2.running && Arrays.equals(torrent2.infoHash, bArrCopyOfRange)) {
                    torrent = torrent2;
                }
            }
            if (torrent == null) {
                socket.close();
                return;
            }
            PeerConn peerConn = new PeerConn(torrent, socket.getInetAddress().getHostAddress() + ":" + socket.getPort());
            torrent.peers.add(peerConn);
            peerConn.serve(socket, bArr);
        } catch (Exception e) {
            try {
                socket.close();
            } catch (Exception e2) {
            }
        }
    }

    final class PeerConn {
        final String addr;
        DataInputStream in;
        DataOutputStream out;
        Socket socket;
        final Torrent t;
        volatile boolean closed = false;
        boolean[] peerHave = new boolean[0];
        boolean peerChokingUs = true;
        boolean amInterested = false;
        int utMetadataId = -1;
        int metadataSize = -1;
        final Map<Integer, byte[]> metadataPieces = new HashMap();
        int metadataRequested = 0;
        final Set<String> outstanding = Collections.synchronizedSet(new HashSet());

        PeerConn(Torrent torrent, String str) {
            this.t = torrent;
            this.addr = str;
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public void connect(String str, int i) {
            try {
                this.socket = new Socket();
                this.socket.connect(new InetSocketAddress(str, i), 8000);
                this.socket.setSoTimeout(45000);
                this.in = new DataInputStream(this.socket.getInputStream());
                this.out = new DataOutputStream(this.socket.getOutputStream());
                sendHandshake();
                byte[] bArr = new byte[68];
                this.in.readFully(bArr);
                if (bArr[0] == 19 && Arrays.equals(Arrays.copyOfRange(bArr, 28, 48), this.t.infoHash)) {
                    afterHandshake(bArr);
                    messageLoop();
                    return;
                }
                close();
            } catch (Exception e) {
                close();
            }
        }

        void serve(Socket socket, byte[] bArr) {
            try {
                this.socket = socket;
                this.in = new DataInputStream(this.socket.getInputStream());
                this.out = new DataOutputStream(this.socket.getOutputStream());
                sendHandshake();
                afterHandshake(bArr);
                messageLoop();
            } catch (Exception e) {
                close();
            }
        }

        private void sendHandshake() throws Exception {
            byte[] bArr = new byte[68];
            bArr[0] = 19;
            System.arraycopy("BitTorrent protocol".getBytes(StandardCharsets.US_ASCII), 0, bArr, 1, 19);
            bArr[25] = (byte) (bArr[25] | 16);
            System.arraycopy(this.t.infoHash, 0, bArr, 28, 20);
            System.arraycopy(TorrentEngine.this.peerId, 0, bArr, 48, 20);
            this.out.write(bArr);
            this.out.flush();
        }

        private void afterHandshake(byte[] bArr) throws Exception {
            if ((bArr[25] & 16) != 0) {
                LinkedHashMap linkedHashMap = new LinkedHashMap();
                linkedHashMap.put("ut_metadata", 1L);
                LinkedHashMap linkedHashMap2 = new LinkedHashMap();
                linkedHashMap2.put("m", linkedHashMap);
                sendMessage(20, concat(new byte[]{0}, Bencode.encode(linkedHashMap2)));
            }
            if (this.t.pieceCount() > 0) {
                byte[] bArr2 = new byte[(this.t.pieceCount() + 7) / 8];
                for (int i = 0; i < this.t.pieceCount(); i++) {
                    if (this.t.have[i]) {
                        int i2 = i / 8;
                        bArr2[i2] = (byte) (bArr2[i2] | ((byte) (1 << (7 - (i % 8)))));
                    }
                }
                sendMessage(5, bArr2);
            }
            sendMessage(2, new byte[0]);
            this.amInterested = true;
        }

        private byte[] concat(byte[] bArr, byte[] bArr2) {
            byte[] bArr3 = new byte[bArr.length + bArr2.length];
            System.arraycopy(bArr, 0, bArr3, 0, bArr.length);
            System.arraycopy(bArr2, 0, bArr3, bArr.length, bArr2.length);
            return bArr3;
        }

        synchronized void sendMessage(int i, byte[] bArr) {
            try {
                if (this.out != null && !this.closed) {
                    this.out.writeInt(bArr.length + 1);
                    this.out.writeByte(i);
                    this.out.write(bArr);
                    this.out.flush();
                }
            } catch (Exception e) {
                close();
            }
        }

        void sendHave(int i) {
            ByteBuffer byteBufferAllocate = ByteBuffer.allocate(4);
            byteBufferAllocate.putInt(i);
            sendMessage(4, byteBufferAllocate.array());
        }

        private void messageLoop() throws Exception {
            long j = 0;
            while (!this.closed && this.t.running) {
                if (this.in.available() == 0) {
                    long jCurrentTimeMillis = System.currentTimeMillis();
                    if (jCurrentTimeMillis - j > 700) {
                        maybeRequestMetadata();
                        fillRequests();
                        j = jCurrentTimeMillis;
                    }
                    Thread.sleep(60L);
                } else {
                    int i = this.in.readInt();
                    if (i < 0 || i > 2000000) {
                        break;
                    }
                    if (i != 0) {
                        byte b = this.in.readByte();
                        byte[] bArr = new byte[i - 1];
                        this.in.readFully(bArr);
                        handle(b, bArr);
                    }
                }
            }
            close();
        }

        private void handle(int i, byte[] bArr) {
            byte[] block;
            ByteBuffer byteBufferWrap = ByteBuffer.wrap(bArr);
            switch (i) {
                case 0:
                    this.peerChokingUs = true;
                    break;
                case 1:
                    this.peerChokingUs = false;
                    fillRequests();
                    break;
                case 2:
                    sendMessage(1, new byte[0]);
                    break;
                case 4:
                    int i2 = byteBufferWrap.getInt();
                    ensurePeerHave();
                    if (i2 >= 0 && i2 < this.peerHave.length) {
                        this.peerHave[i2] = true;
                        break;
                    }
                    break;
                case 5:
                    ensurePeerHave();
                    for (int i3 = 0; i3 < this.peerHave.length; i3++) {
                        int i4 = i3 / 8;
                        if (i4 < bArr.length) {
                            this.peerHave[i3] = (bArr[i4] & (1 << (7 - (i3 % 8)))) != 0;
                        }
                    }
                    break;
                case 6:
                    int i5 = byteBufferWrap.getInt();
                    int i6 = byteBufferWrap.getInt();
                    int i7 = byteBufferWrap.getInt();
                    if (i7 > 0 && i7 <= 131072 && i5 >= 0 && i5 < this.t.pieceCount() && this.t.have[i5] && (block = TorrentEngine.this.readBlock(this.t, i5, i6, i7)) != null) {
                        ByteBuffer byteBufferAllocate = ByteBuffer.allocate(block.length + 8);
                        byteBufferAllocate.putInt(i5);
                        byteBufferAllocate.putInt(i6);
                        byteBufferAllocate.put(block);
                        sendMessage(7, byteBufferAllocate.array());
                        this.t.uploaded += (long) block.length;
                        break;
                    }
                    break;
                case 7:
                    int i8 = byteBufferWrap.getInt();
                    int i9 = byteBufferWrap.getInt();
                    byte[] bArrCopyOfRange = Arrays.copyOfRange(bArr, 8, bArr.length);
                    this.outstanding.remove(i8 + ":" + i9);
                    onBlock(i8, i9, bArrCopyOfRange);
                    fillRequests();
                    break;
                case 20:
                    handleExtended(bArr);
                    break;
            }
        }

        private void ensurePeerHave() {
            if (this.peerHave.length != this.t.pieceCount()) {
                this.peerHave = new boolean[this.t.pieceCount()];
            }
        }

        private void handleExtended(byte[] bArr) {
            if (bArr.length < 1) {
                return;
            }
            int i = bArr[0] & 255;
            if (i == 0) {
                try {
                    Map<String, Object> mapAsDict = Bencode.asDict(Bencode.parse(Arrays.copyOfRange(bArr, 1, bArr.length)));
                    if (mapAsDict == null) {
                        return;
                    }
                    Map<String, Object> mapAsDict2 = Bencode.asDict(mapAsDict.get("m"));
                    if (mapAsDict2 != null) {
                        this.utMetadataId = (int) Bencode.asLong(mapAsDict2.get("ut_metadata"), -1L);
                    }
                    this.metadataSize = (int) Bencode.asLong(mapAsDict.get("metadata_size"), -1L);
                    maybeRequestMetadata();
                    return;
                } catch (Exception e) {
                    return;
                }
            }
            if (i == 1 && this.t.pieceCount() == 0) {
                try {
                    Bencode.Parser parser = new Bencode.Parser(Arrays.copyOfRange(bArr, 1, bArr.length));
                    Map<String, Object> mapAsDict3 = Bencode.asDict(parser.parse());
                    if (mapAsDict3 == null) {
                        return;
                    }
                    long jAsLong = Bencode.asLong(mapAsDict3.get("msg_type"), -1L);
                    long jAsLong2 = Bencode.asLong(mapAsDict3.get("piece"), -1L);
                    if (jAsLong == 1 && jAsLong2 >= 0) {
                        this.metadataPieces.put(Integer.valueOf((int) jAsLong2), Arrays.copyOfRange(bArr, parser.pos + 1, bArr.length));
                        int i2 = this.metadataSize > 0 ? ((this.metadataSize + 16384) - 1) / 16384 : -1;
                        if (i2 > 0 && this.metadataPieces.size() >= i2) {
                            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                            for (int i3 = 0; i3 < i2; i3++) {
                                byte[] bArr2 = this.metadataPieces.get(Integer.valueOf(i3));
                                if (bArr2 == null) {
                                    return;
                                }
                                byteArrayOutputStream.write(bArr2);
                            }
                            if (TorrentEngine.this.applyMetadata(this.t, Arrays.copyOf(byteArrayOutputStream.toByteArray(), this.metadataSize))) {
                                ensurePeerHave();
                                sendMessage(2, new byte[0]);
                            } else {
                                this.metadataPieces.clear();
                                this.metadataRequested = 0;
                            }
                        }
                    }
                } catch (Exception e2) {
                }
            }
        }

        private void maybeRequestMetadata() {
            if (this.t.pieceCount() > 0 || this.utMetadataId < 0 || this.metadataSize <= 0) {
                return;
            }
            int i = ((this.metadataSize + 16384) - 1) / 16384;
            int i2 = 0;
            for (int i3 = 0; i3 < i && i2 < 4; i3++) {
                if (!this.metadataPieces.containsKey(Integer.valueOf(i3))) {
                    LinkedHashMap linkedHashMap = new LinkedHashMap();
                    linkedHashMap.put("msg_type", 0L);
                    linkedHashMap.put("piece", Long.valueOf(i3));
                    sendMessage(20, concat(new byte[]{(byte) this.utMetadataId}, Bencode.encode(linkedHashMap)));
                    i2++;
                }
            }
        }

        private void onBlock(int i, int i2, byte[] bArr) {
            if (i < 0 || i >= this.t.pieceCount() || this.t.have[i]) {
                return;
            }
            final int iPieceSize = (int) this.t.pieceSize(i);
            byte[] bArrComputeIfAbsent = this.t.partial.computeIfAbsent(Integer.valueOf(i), new Function() { // from class: app.control.launcher.TorrentEngine$PeerConn$$ExternalSyntheticLambda0
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return TorrentEngine.PeerConn.lambda$onBlock$0(iPieceSize, (Integer) obj);
                }
            });
            boolean[] zArrComputeIfAbsent = this.t.partialBlocks.computeIfAbsent(Integer.valueOf(i), new Function() { // from class: app.control.launcher.TorrentEngine$PeerConn$$ExternalSyntheticLambda1
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return TorrentEngine.PeerConn.lambda$onBlock$1(iPieceSize, (Integer) obj);
                }
            });
            if (bArr.length + i2 > iPieceSize) {
                return;
            }
            System.arraycopy(bArr, 0, bArrComputeIfAbsent, i2, bArr.length);
            int i3 = i2 / 16384;
            if (i3 < zArrComputeIfAbsent.length) {
                zArrComputeIfAbsent[i3] = true;
            }
            for (boolean z : zArrComputeIfAbsent) {
                if (!z) {
                    return;
                }
            }
            this.t.partial.remove(Integer.valueOf(i));
            this.t.partialBlocks.remove(Integer.valueOf(i));
            TorrentEngine.this.verifyAndStore(this.t, i, bArrComputeIfAbsent);
        }

        static /* synthetic */ byte[] lambda$onBlock$0(int i, Integer num) {
            return new byte[i];
        }

        static /* synthetic */ boolean[] lambda$onBlock$1(int i, Integer num) {
            return new boolean[((i + 16384) - 1) / 16384];
        }

        private void fillRequests() {
            if (this.peerChokingUs || this.t.pieceCount() == 0 || this.closed) {
                return;
            }
            ensurePeerHave();
            int size = 8 - this.outstanding.size();
            if (size <= 0) {
                return;
            }
            int iPieceCount = this.t.pieceCount();
            final int[] iArr = new int[iPieceCount];
            Iterator<PeerConn> it = this.t.peers.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                PeerConn next = it.next();
                for (int i = 0; i < Math.min(iPieceCount, next.peerHave.length); i++) {
                    if (next.peerHave[i]) {
                        iArr[i] = iArr[i] + 1;
                    }
                }
            }
            ArrayList arrayList = new ArrayList();
            for (int i2 = 0; i2 < this.t.pieceCount(); i2++) {
                if (!this.t.have[i2] && i2 < this.peerHave.length && this.peerHave[i2]) {
                    arrayList.add(Integer.valueOf(i2));
                }
            }
            arrayList.sort(new Comparator() { // from class: app.control.launcher.TorrentEngine$PeerConn$$ExternalSyntheticLambda2
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int[] iArr2 = iArr;
                    return Integer.compare(iArr2[((Integer) obj).intValue()], iArr2[((Integer) obj2).intValue()]);
                }
            });
            Iterator it2 = arrayList.iterator();
            while (it2.hasNext()) {
                int iIntValue = ((Integer) it2.next()).intValue();
                if (size > 0) {
                    int iPieceSize = (int) this.t.pieceSize(iIntValue);
                    boolean[] zArr = this.t.partialBlocks.get(Integer.valueOf(iIntValue));
                    for (int i3 = 0; i3 < iPieceSize && size > 0; i3 += 16384) {
                        int i4 = i3 / 16384;
                        if (zArr == null || i4 >= zArr.length || !zArr[i4]) {
                            String str = iIntValue + ":" + i3;
                            if (!this.outstanding.contains(str)) {
                                int iMin = Math.min(16384, iPieceSize - i3);
                                ByteBuffer byteBufferAllocate = ByteBuffer.allocate(12);
                                byteBufferAllocate.putInt(iIntValue);
                                byteBufferAllocate.putInt(i3);
                                byteBufferAllocate.putInt(iMin);
                                sendMessage(6, byteBufferAllocate.array());
                                this.outstanding.add(str);
                                size--;
                            }
                        }
                    }
                } else {
                    return;
                }
            }
        }

        void close() {
            if (this.closed) {
                return;
            }
            this.closed = true;
            this.t.peers.remove(this);
            try {
                if (this.socket != null) {
                    this.socket.close();
                }
            } catch (Exception e) {
            }
            this.t.knownPeers.remove(this.addr);
        }
    }

    static byte[] hexToBytes(String str) {
        int length = str.length() / 2;
        byte[] bArr = new byte[length];
        for (int i = 0; i < length; i++) {
            int i2 = i * 2;
            bArr[i] = (byte) Integer.parseInt(str.substring(i2, i2 + 2), 16);
        }
        return bArr;
    }

    static String bytesToHex(byte[] bArr) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bArr) {
            sb.append(String.format("%02x", Integer.valueOf(b & 255)));
        }
        return sb.toString();
    }

    static byte[] base32ToBytes(String str) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        int i = 0;
        int i2 = 0;
        for (char c : str.toCharArray()) {
            int iIndexOf = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".indexOf(c);
            if (iIndexOf >= 0) {
                i = (i << 5) | iIndexOf;
                i2 += 5;
                if (i2 >= 8) {
                    i2 -= 8;
                    byteArrayOutputStream.write((i >> i2) & 255);
                }
            }
        }
        return byteArrayOutputStream.toByteArray();
    }
}
