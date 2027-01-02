/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

public class ImageShareProvider extends ContentProvider {
    public static final String AUTHORITY = "app.control.launcher.imageshare";
    private static final Object LOCK;
    private static final UriMatcher MATCHER = new UriMatcher(-1);
    public static final String PNG_MIME = "image/png";
    private static final Map<String, Entry> REGISTRY;
    private static final int TOKEN_FILE = 1;

    static {
        MATCHER.addURI(AUTHORITY, "*/shot.png", 1);
        LOCK = new Object();
        REGISTRY = new HashMap();
    }

    private static final class Entry {
        final String displayName;
        final File file;

        Entry(File file, String str) {
            this.file = file;
            this.displayName = str;
        }
    }

    @Override // android.content.ContentProvider
    public boolean onCreate() {
        IntegrityGuard.check(getContext());
        return true;
    }

    public static Uri register(File file, String str) {
        byte[] bArr = new byte[16];
        new SecureRandom().nextBytes(bArr);
        StringBuilder sb = new StringBuilder(32);
        for (int i = 0; i < 16; i++) {
            sb.append(String.format("%02x", Integer.valueOf(bArr[i] & 255)));
        }
        synchronized (LOCK) {
            REGISTRY.clear();
            REGISTRY.put(sb.toString(), new Entry(file, str));
        }
        return new Uri.Builder().scheme("content").authority(AUTHORITY).appendPath(sb.toString()).appendPath("shot.png").build();
    }

    private Entry lookup(Uri uri) {
        Entry entry;
        if (MATCHER.match(uri) != 1) {
            return null;
        }
        String str = uri.getPathSegments().get(0);
        synchronized (LOCK) {
            entry = REGISTRY.get(str);
        }
        return entry;
    }

    @Override // android.content.ContentProvider
    public ParcelFileDescriptor openFile(Uri uri, String str) throws FileNotFoundException {
        if (!"r".equals(str) && !"rt".equals(str)) {
            throw new FileNotFoundException("read-only");
        }
        Entry entryLookup = lookup(uri);
        if (entryLookup == null || entryLookup.file == null || !entryLookup.file.isFile()) {
            throw new FileNotFoundException("no such share");
        }
        return ParcelFileDescriptor.open(entryLookup.file, 268435456);
    }

    @Override // android.content.ContentProvider
    public Cursor query(Uri uri, String[] strArr, String str, String[] strArr2, String str2) {
        Entry entryLookup = lookup(uri);
        if (entryLookup == null) {
            return null;
        }
        MatrixCursor matrixCursor = new MatrixCursor(new String[]{"_display_name", "_size"});
        matrixCursor.addRow(new Object[]{entryLookup.displayName, Long.valueOf(entryLookup.file.length())});
        return matrixCursor;
    }

    @Override // android.content.ContentProvider
    public String getType(Uri uri) {
        if (lookup(uri) != null) {
            return PNG_MIME;
        }
        return null;
    }

    @Override // android.content.ContentProvider
    public Uri insert(Uri uri, ContentValues contentValues) {
        throw new UnsupportedOperationException("read-only");
    }

    @Override // android.content.ContentProvider
    public int delete(Uri uri, String str, String[] strArr) {
        throw new UnsupportedOperationException("read-only");
    }

    @Override // android.content.ContentProvider
    public int update(Uri uri, ContentValues contentValues, String str, String[] strArr) {
        throw new UnsupportedOperationException("read-only");
    }
}
