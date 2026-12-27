/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.ArchiveInputStream;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream;

final class ArchiveExtractor {
    private ArchiveExtractor() {
    }

    static boolean isArchive(File file) {
        String lowerCase = file.getName().toLowerCase();
        return lowerCase.endsWith(".zip") || lowerCase.endsWith(".7z") || lowerCase.endsWith(".tar") || lowerCase.endsWith(".tar.gz") || lowerCase.endsWith(".tgz") || lowerCase.endsWith(".gz") || lowerCase.endsWith(".tar.bz2") || lowerCase.endsWith(".tbz2") || lowerCase.endsWith(".bz2") || lowerCase.endsWith(".tar.xz") || lowerCase.endsWith(".txz") || lowerCase.endsWith(".xz");
    }

    static String baseName(File file) {
        String name = file.getName();
        String lowerCase = name.toLowerCase();
        String[] strArr = {".tar.gz", ".tar.bz2", ".tar.xz", ".tgz", ".tbz2", ".txz", ".zip", ".7z", ".tar", ".gz", ".bz2", ".xz"};
        for (int i = 0; i < 12; i++) {
            String str = strArr[i];
            if (lowerCase.endsWith(str)) {
                return name.substring(0, name.length() - str.length());
            }
        }
        int iLastIndexOf = name.lastIndexOf(46);
        return iLastIndexOf > 0 ? name.substring(0, iLastIndexOf) : name;
    }

    static int extract(File file, File file2) throws Exception {
        InputStream gzipCompressorInputStream;
        InputStream bZip2CompressorInputStream;
        String lowerCase = file.getName().toLowerCase();
        file2.mkdirs();
        if (lowerCase.endsWith(".7z")) {
            return extract7z(file, file2);
        }
        if (lowerCase.endsWith(".zip")) {
            BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(file));
            try {
                ZipArchiveInputStream zipArchiveInputStream = new ZipArchiveInputStream(bufferedInputStream);
                try {
                    int iDrain = drain(zipArchiveInputStream, file2);
                    zipArchiveInputStream.close();
                    bufferedInputStream.close();
                    return iDrain;
                } catch (Throwable th) {
                    try {
                        zipArchiveInputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Throwable th3) {
                try {
                    bufferedInputStream.close();
                } catch (Throwable th4) {
                    th3.addSuppressed(th4);
                }
                throw th3;
            }
        }
        if (lowerCase.endsWith(".tar") || lowerCase.endsWith(".tar.gz") || lowerCase.endsWith(".tgz") || lowerCase.endsWith(".tar.bz2") || lowerCase.endsWith(".tbz2") || lowerCase.endsWith(".tar.xz") || lowerCase.endsWith(".txz")) {
            BufferedInputStream bufferedInputStream2 = new BufferedInputStream(new FileInputStream(file));
            try {
                if (lowerCase.endsWith(".gz") || lowerCase.endsWith(".tgz")) {
                    gzipCompressorInputStream = new GzipCompressorInputStream(bufferedInputStream2);
                } else if (lowerCase.endsWith(".bz2") || lowerCase.endsWith(".tbz2")) {
                    gzipCompressorInputStream = new BZip2CompressorInputStream(bufferedInputStream2);
                } else {
                    gzipCompressorInputStream = (lowerCase.endsWith(".xz") || lowerCase.endsWith(".txz")) ? new XZCompressorInputStream(bufferedInputStream2) : bufferedInputStream2;
                }
                TarArchiveInputStream tarArchiveInputStream = new TarArchiveInputStream(gzipCompressorInputStream);
                try {
                    int iDrain2 = drain(tarArchiveInputStream, file2);
                    tarArchiveInputStream.close();
                    bufferedInputStream2.close();
                    return iDrain2;
                } catch (Throwable th5) {
                    try {
                        tarArchiveInputStream.close();
                    } catch (Throwable th6) {
                        th5.addSuppressed(th6);
                    }
                    throw th5;
                }
            } catch (Throwable th7) {
                try {
                    bufferedInputStream2.close();
                } catch (Throwable th8) {
                    th7.addSuppressed(th8);
                }
                throw th7;
            }
        }
        if (lowerCase.endsWith(".gz") || lowerCase.endsWith(".bz2") || lowerCase.endsWith(".xz")) {
            File file3 = new File(file2, baseName(file));
            BufferedInputStream bufferedInputStream3 = new BufferedInputStream(new FileInputStream(file));
            try {
                if (lowerCase.endsWith(".gz")) {
                    bZip2CompressorInputStream = new GzipCompressorInputStream(bufferedInputStream3);
                } else {
                    bZip2CompressorInputStream = lowerCase.endsWith(".bz2") ? new BZip2CompressorInputStream(bufferedInputStream3) : new XZCompressorInputStream(bufferedInputStream3);
                }
                copy(bZip2CompressorInputStream, file3);
                bufferedInputStream3.close();
                return 1;
            } catch (Throwable th9) {
                try {
                    bufferedInputStream3.close();
                } catch (Throwable th10) {
                    th9.addSuppressed(th10);
                }
                throw th9;
            }
        }
        throw new Exception("Unsupported archive type");
    }

    private static int drain(ArchiveInputStream<?> archiveInputStream, File file) throws Exception {
        byte[] bArr = new byte[65536];
        int i = 0;
        while (true) {
            ArchiveEntry nextEntry = archiveInputStream.getNextEntry();
            if (nextEntry != null) {
                File fileSafeChild = safeChild(file, nextEntry.getName());
                if (fileSafeChild != null) {
                    if (nextEntry.isDirectory()) {
                        fileSafeChild.mkdirs();
                    } else {
                        File parentFile = fileSafeChild.getParentFile();
                        if (parentFile != null) {
                            parentFile.mkdirs();
                        }
                        FileOutputStream fileOutputStream = new FileOutputStream(fileSafeChild);
                        while (true) {
                            try {
                                int i2 = archiveInputStream.read(bArr);
                                if (i2 <= 0) {
                                    break;
                                }
                                fileOutputStream.write(bArr, 0, i2);
                            } catch (Throwable th) {
                                try {
                                    fileOutputStream.close();
                                } catch (Throwable th2) {
                                    th.addSuppressed(th2);
                                }
                                throw th;
                            }
                        }
                        fileOutputStream.close();
                        i++;
                    }
                }
            } else {
                return i;
            }
        }
    }

    // M2: try-with-resources corrupted by jadx (close+throw inside copy
    // loop). Restored clean form, same traversal/safeChild/count.
    private static int extract7z(File file, File file2) throws Exception {
        byte[] bArr = new byte[65536];
        int i = 0;
        try (SevenZFile sevenZFile = new SevenZFile(file)) {
            SevenZArchiveEntry nextEntry;
            while ((nextEntry = sevenZFile.getNextEntry()) != null) {
                File fileSafeChild = safeChild(file2, nextEntry.getName());
                if (fileSafeChild != null) {
                    if (nextEntry.isDirectory()) {
                        fileSafeChild.mkdirs();
                    } else {
                        File parentFile = fileSafeChild.getParentFile();
                        if (parentFile != null) {
                            parentFile.mkdirs();
                        }
                        try (FileOutputStream fileOutputStream = new FileOutputStream(fileSafeChild)) {
                            int i2;
                            while ((i2 = sevenZFile.read(bArr)) > 0) {
                                fileOutputStream.write(bArr, 0, i2);
                            }
                        }
                        i++;
                    }
                }
            }
        }
        return i;
    }

    private static File safeChild(File file, String str) throws Exception {
        File canonicalFile = new File(file, str).getCanonicalFile();
        if (canonicalFile.getPath().startsWith(file.getCanonicalPath())) {
            return canonicalFile;
        }
        return null;
    }

    private static void copy(InputStream inputStream, File file) throws Exception {
        byte[] bArr = new byte[65536];
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        while (true) {
            try {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    fileOutputStream.close();
                    return;
                }
                fileOutputStream.write(bArr, 0, i);
            } catch (Throwable th) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        }
    }
}
