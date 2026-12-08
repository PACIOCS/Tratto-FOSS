package dev.paciocs.tratto;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Locale;

/** Provider minimale per condividere file dalla cartella cache/share (in scrittura solo le foto della fotocamera). */
public class ShareProvider extends ContentProvider {
    public static final String AUTHORITY = "dev.paciocs.tratto.foss.share";
    /** File scrivibili dall'app fotocamera (vedi DocScanner). */
    static final String CAMERA_PREFIX = "cam_";

    public static File shareDir(Context ctx) {
        File d = new File(ctx.getCacheDir(), "share");
        d.mkdirs();
        return d;
    }

    public static Uri uriFor(Context ctx, File f) {
        return new Uri.Builder().scheme("content").authority(AUTHORITY).appendPath(f.getName()).build();
    }

    @Override public boolean onCreate() { return true; }

    private File fileFor(Uri uri) throws FileNotFoundException {
        Context ctx = getContext();
        if (ctx == null) throw new FileNotFoundException("Contesto non disponibile");
        String name = uri.getLastPathSegment();
        if (name == null || name.isEmpty() || name.contains("/") || name.equals(".") || name.equals(".."))
            throw new FileNotFoundException("Percorso non valido");
        File dir = shareDir(ctx);
        File f = new File(dir, name);
        try {
            String dirPath = dir.getCanonicalPath() + File.separator;
            if (!f.getCanonicalPath().startsWith(dirPath)) throw new FileNotFoundException("Percorso non valido");
        } catch (IOException e) {
            throw new FileNotFoundException("Percorso non valido");
        }
        return f;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File f = fileFor(uri);
        if (mode != null && !mode.equals("r")) {
            // solo la foto in attesa dalla fotocamera può essere scritta
            if (!f.getName().startsWith(CAMERA_PREFIX)) throw new SecurityException("Solo lettura");
            return ParcelFileDescriptor.open(f, ParcelFileDescriptor.parseMode(mode));
        }
        if (!f.exists()) throw new FileNotFoundException(f.getName());
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        String name = uri.getLastPathSegment();
        if (name == null) return "application/octet-stream";
        String n = name.toLowerCase(Locale.ROOT);
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg")) return "image/jpeg";
        if (n.endsWith(".m4a")) return "audio/mp4";
        return "application/octet-stream";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        File f;
        try { f = fileFor(uri); } catch (FileNotFoundException e) { return null; }
        if (projection == null) projection = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        String[] cols = new String[projection.length];
        Object[] vals = new Object[projection.length];
        int n = 0;
        for (String col : projection) {
            if (OpenableColumns.DISPLAY_NAME.equals(col)) {
                cols[n] = col; vals[n++] = f.getName();
            } else if (OpenableColumns.SIZE.equals(col)) {
                cols[n] = col; vals[n++] = f.length();
            }
        }
        String[] c2 = new String[n];
        Object[] v2 = new Object[n];
        System.arraycopy(cols, 0, c2, 0, n);
        System.arraycopy(vals, 0, v2, 0, n);
        MatrixCursor mc = new MatrixCursor(c2, 1);
        mc.addRow(v2);
        return mc;
    }

    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException("Sola lettura"); }

    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Sola lettura");
    }

    @Override public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Sola lettura");
    }
}
