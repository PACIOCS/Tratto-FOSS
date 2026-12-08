package dev.paciocs.tratto;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.media.ExifInterface;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Versione libera (F-Droid): al posto dello scanner di Google Play services scatta una foto
 * con l'app fotocamera del dispositivo. Il risultato arriva in onActivityResult
 * (con questa intent "data" può essere null).
 */
public final class DocScanner {
    private DocScanner() {}

    private static final String PREFS = "docscanner", KEY_FILE = "file";
    private static final int MAX_SIDE = 2400;

    /** true se sul dispositivo c'è un'app fotocamera. */
    public static boolean available(Context ctx) {
        return new Intent(MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(ctx.getPackageManager()) != null;
    }

    /** Apre la fotocamera; il risultato arriva in a.onActivityResult(requestCode, RESULT_OK, data). */
    public static void start(Activity a, int requestCode) {
        try {
            File f = new File(ShareProvider.shareDir(a), ShareProvider.CAMERA_PREFIX + UUID.randomUUID() + ".jpg");
            a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_FILE, f.getAbsolutePath()).apply();
            Uri out = ShareProvider.uriFor(a, f);
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, out);
            i.setClipData(ClipData.newRawUri("", out));
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivityForResult(i, requestCode);
        } catch (Throwable t) {
            Toast.makeText(a, "Fotocamera non disponibile su questo dispositivo", Toast.LENGTH_LONG).show();
        }
    }

    /** Foto appena scattata, raddrizzata e ridimensionata; null se non c'è. */
    private static File takePhoto(Context ctx) {
        String path = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_FILE, null);
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_FILE).apply();
        if (path == null) return null;
        File f = new File(path);
        if (!f.exists() || f.length() == 0) return null;
        try {
            normalize(f);
        } catch (Throwable t) {
            t.printStackTrace();
        }
        return f;
    }

    /** Applica la rotazione EXIF e limita il lato lungo a MAX_SIDE pixel. */
    private static void normalize(File f) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        if (b == null) return;
        int rot;
        switch (new ExifInterface(f.getAbsolutePath()).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            case ExifInterface.ORIENTATION_ROTATE_90: rot = 90; break;
            case ExifInterface.ORIENTATION_ROTATE_180: rot = 180; break;
            case ExifInterface.ORIENTATION_ROTATE_270: rot = 270; break;
            default: rot = 0;
        }
        float scale = Math.min(1f, MAX_SIDE / (float) Math.max(b.getWidth(), b.getHeight()));
        if (rot != 0 || scale < 1f) {
            Matrix m = new Matrix();
            m.postScale(scale, scale);
            m.postRotate(rot);
            Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            if (r != b) b.recycle();
            b = r;
        }
        try (FileOutputStream out = new FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.JPEG, 90, out);
        }
        b.recycle();
    }

    /** PDF di una pagina con la foto scattata, oppure null. */
    public static Uri pdfFromResult(Context ctx, Intent data) {
        File img = takePhoto(ctx);
        if (img == null) return null;
        Bitmap b = BitmapFactory.decodeFile(img.getAbsolutePath());
        img.delete();
        if (b == null) return null;
        File pdf = new File(ShareProvider.shareDir(ctx), "foto_" + UUID.randomUUID() + ".pdf");
        PdfDocument doc = new PdfDocument();
        try {
            // pagina larga come un A4 (595 pt), alta in proporzione alla foto
            int w = 595, h = Math.max(1, Math.round(595f * b.getHeight() / b.getWidth()));
            PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(w, h, 1).create());
            Canvas c = page.getCanvas();
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            c.drawBitmap(b, null, new android.graphics.Rect(0, 0, w, h), p);
            doc.finishPage(page);
            try (FileOutputStream out = new FileOutputStream(pdf)) {
                doc.writeTo(out);
            }
            return Uri.fromFile(pdf);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            doc.close();
            b.recycle();
        }
    }

    /** La foto scattata come unica pagina, oppure lista vuota. */
    public static List<Uri> pagesFromResult(Context ctx, Intent data) {
        ArrayList<Uri> out = new ArrayList<>();
        File img = takePhoto(ctx);
        if (img != null) out.add(Uri.fromFile(img));
        return out;
    }
}
