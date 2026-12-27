/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.webkit.MimeTypeMap;
import java.io.File;
import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class DownloadsProvider extends ContentProvider {
    static final String AUTHORITY = "app.control.launcher.downloads";

    static Uri uriFor(Context context, File file) {
        return new Uri.Builder().scheme("content").authority(AUTHORITY).appendPath("file").appendPath(Base64.getUrlEncoder().withoutPadding().encodeToString(file.getAbsolutePath().getBytes(StandardCharsets.UTF_8))).build();
    }

    private File resolve(Uri uri) {
        try {
            String lastPathSegment = uri.getLastPathSegment();
            if (lastPathSegment == null) {
                return null;
            }
            File canonicalFile = new File(new String(Base64.getUrlDecoder().decode(lastPathSegment), StandardCharsets.UTF_8)).getCanonicalFile();
            if (canonicalFile.isFile() && canonicalFile.canRead()) {
                return canonicalFile;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.ContentProvider
    public boolean onCreate() {
        Context context = getContext();
        IntegrityGuard.check(context);
        CrashGuard.install(context);
        StartupGuard.breadcrumb(context, "provider-downloads-3.172");
        return true;
    }

    @Override // android.content.ContentProvider
    public ParcelFileDescriptor openFile(Uri uri, String str) throws FileNotFoundException {
        File fileResolve = resolve(uri);
        if (fileResolve == null) {
            throw new FileNotFoundException("not a Control download");
        }
        return ParcelFileDescriptor.open(fileResolve, 268435456);
    }

    @Override // android.content.ContentProvider
    public String getType(Uri uri) {
        File fileResolve = resolve(uri);
        if (fileResolve == null) {
            return "application/octet-stream";
        }
        String name = fileResolve.getName();
        int iLastIndexOf = name.lastIndexOf(46);
        String mimeTypeFromExtension = MimeTypeMap.getSingleton().getMimeTypeFromExtension(iLastIndexOf >= 0 ? name.substring(iLastIndexOf + 1).toLowerCase() : "");
        return mimeTypeFromExtension != null ? mimeTypeFromExtension : "application/octet-stream";
    }

    @Override // android.content.ContentProvider
    public Cursor query(Uri uri, String[] strArr, String str, String[] strArr2, String str2) {
        return null;
    }

    @Override // android.content.ContentProvider
    public Uri insert(Uri uri, ContentValues contentValues) {
        return null;
    }

    @Override // android.content.ContentProvider
    public int delete(Uri uri, String str, String[] strArr) {
        return 0;
    }

    @Override // android.content.ContentProvider
    public int update(Uri uri, ContentValues contentValues, String str, String[] strArr) {
        return 0;
    }
}
